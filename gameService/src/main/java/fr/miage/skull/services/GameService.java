package fr.miage.skull.services;
import fr.miage.skull.DTOs.*;
import fr.miage.skull.DTOs.NotificationDTOs.*;
import fr.miage.skull.Entities.*;
import fr.miage.skull.Exceptions.*;
import fr.miage.skull.Models.*;
import fr.miage.skull.repositories.*;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;
import java.util.stream.Stream;

@Service
public class GameService {

    private final List<String> iaListe = new ArrayList<>(List.of("AliceIA", "BobIA", "CharlyIA", "DavidIA", "EmmaIA"));
    private final PartieRepository partieRepository;
    private final TuileRepository tuileRepository;
    private final MancheRepository mancheRepository;
    private final EnchereRepository enchereRepository;
    private final EvenementRepository evenementRepository;
    private final RevelationRepository revelationRepository;
    private final NotificationService notificationService;
    private final IAService iaService;
    private final Random random = new Random();
    private final PoseTuileRepository poseTuileRepository;
    private final PasseRepository passeRepository;
    private final WebClient webClient;

    public GameService(PartieRepository partieRepository, MancheRepository mancheRepository,
                       EnchereRepository enchereRepository, EvenementRepository evenementRepository,
                       RevelationRepository revelationRepository, TuileRepository tuileRepository, NotificationService notificationService, IAService iaService, PoseTuileRepository poseTuileRepository,
                       PasseRepository passeRepository, WebClient.Builder builder, @Value("${player-service.url}") String playerServiceUrl) {

        this.partieRepository = partieRepository;
        this.mancheRepository = mancheRepository;
        this.enchereRepository = enchereRepository;
        this.evenementRepository = evenementRepository;
        this.tuileRepository = tuileRepository;
        this.revelationRepository = revelationRepository;
        this.notificationService = notificationService;
        this.iaService = iaService;
        this.poseTuileRepository = poseTuileRepository;
        this.passeRepository = passeRepository;
        this.webClient = builder
                .baseUrl(playerServiceUrl)
                .build();
    }


    @Transactional
    public PartieEntity creePartie(CreerPartieDTO dto, String joueur) throws InvalidPayloadException {
        if(dto.getNbJoueurs()>6 || dto.getNbJoueurs()<3){
            throw new InvalidPayloadException("Nombre de joueurs invalide");
        }
        if(dto.getNbIA()>(dto.getNbJoueurs()-1)|| dto.getNbIA()<0){
            throw new InvalidPayloadException("Nombre d'IA invalide");
        }
        PartieEntity partieEntity=new PartieEntity(dto.getNbJoueurs());
        for(int i=0;i<dto.getNbIA();i++){
            JoueurPartie joueurIA = new JoueurPartie(iaListe.get(i), 1);
            partieEntity.ajoutJoueur(joueurIA);
            partieEntity.ajoutJoueurIA(iaListe.get(i));
        }
        this.partieRepository.save(partieEntity);
        return partieEntity;
    }

    public List<PartieEntity> consulterToutesParties(){
        return this.partieRepository.findAll().stream()
                .filter(partie -> partie.getMancheEntities() == null || partie.getMancheEntities().isEmpty())
                .toList();
    }

    public PartieEntity consulterPartie(Long id) throws NotFoundException {
        return this.partieRepository.findById(id).orElseThrow(() -> new NotFoundException("Partie introuvable"));
    }

    @Transactional
    public void rejoindrePartie(Long partieId, String joueur) throws UnauthorizedException, NotFoundException, ConflictException {
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Partie inexistante"));

        if (partie.getJoueurs().stream().anyMatch(j -> j.getPseudo().equals(joueur))) {
            return;
        }
        if (partie.getMancheEntities().isEmpty() == false) {
            throw new ConflictException("Partie en cours");
        }
        if (partie.getJoueurs().size() >= partie.getNbJoueurs()) {
            throw new ConflictException("Partie complète");
        }

        MembreDetailResponseDTO membre = getMembreDetail(joueur);
        partie.ajoutJoueur(new JoueurPartie(joueur, membre.getSet()));
        this.partieRepository.save(partie);
        notifierJoueurs(partie, TypeAction.JOUEUR_REJOINT, new JoueurNotificationDTO(joueur));
        if (partie.getJoueurs().size() == partie.getNbJoueurs()) {
            //notifier aux joueurs debut de partie
            demarrer(partie);
        }
    }

    @Transactional
    public EnchereEntity consulterEnchereCourante(Long partieId) throws NotFoundException {
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Manche introuvable"));
        MancheEntity manche = getLastManche(partie);
        return derniereEnchere(manche);
    }

    @Transactional
    public EtatMancheData encherir(Long partieId, String pseudo, EnchereEntity enchere) throws InvalidPayloadException, UnauthorizedException, NotFoundException, ConflictException {
        if (enchere.getValeur() == null || enchere.getJoueurEntity() == null) {
            throw new InvalidPayloadException("Champs invalides ou manquants");
        }
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Partie ou manche introuvable"));
        MancheEntity manche = getLastManche(partie);

        EnchereEntity derniere = derniereEnchere(manche);
        int enchereCourante = 0;
        if (derniere != null) {
            enchereCourante = derniere.getValeur();
        }
        int tuilesPosees = nombreTuilesPosees(manche);
        boolean possible = pseudo.equals(enchere.getJoueurEntity().getPseudo())
                && partie.getJoueurs().stream().anyMatch(j -> j.getPseudo().equals(pseudo))
                && aPasse(manche, pseudo) == false
                && Boolean.TRUE.equals(manche.getEstEnCours())
                && manche.getJoueurEntity() == null
                && partie.getJoueurCourant() != null && partie.getJoueurCourant().equals(pseudo)
                && enchere.getValeur() > enchereCourante && enchere.getValeur() <= tuilesPosees;
        if (possible == false) {
            throw new ConflictException("Enchère impossible");
        }
        JoueurPartie joueur = partie.getJoueurs().stream()
                .filter(j -> j.getPseudo().equals(pseudo)).findFirst().orElse(null);
        enchere.setJoueurEntity(joueur);
        this.enchereRepository.save(enchere);
        manche.getCoupEntities().add(enchere);

        notifierJoueurs(partie, TypeAction.ENCHERIR, new EnchereNotificationDTO(pseudo, enchere.getValeur()));

        //Fin des enchères
        if (enchere.getValeur() == tuilesPosees) {
            manche.setJoueurEntity(pseudo);
            // notifier du challenger
            notifierJoueurs(partie, TypeAction.FIN_ENCHERE, new JoueurNotificationDTO(pseudo));
        } else {
            prochainJoueur(partie);
        }
        this.mancheRepository.save(manche);
        if (enchere.getValeur() == tuilesPosees
                && ( partie.getJoueursIA().contains(pseudo) || (partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().equals(partie.getJoueurCourant()))))){
            tourIA(partie);
        }
        return new EtatMancheData(manche, enchere);
    }

    @Transactional
    public RevelationData revelerTuile(Long partieId, String pseudo, String revelerJoueurPseudo) throws UnauthorizedException, NotFoundException, ConflictException {
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Partie ou manche introuvable"));
        MancheEntity manche = getLastManche(partie);

        String challenger = manche.getJoueurEntity();
        if (Boolean.TRUE.equals(manche.getEstEnCours()) == false || challenger == null
                || !challenger.equals(pseudo)) {
            throw new ConflictException("Révélation impossible");
        }
        JoueurPartie revelerJoueur = partie.getJoueurs().stream()
                .filter(joueur -> joueur.getPseudo().equals(revelerJoueurPseudo))
                .findFirst().orElseThrow(() -> new NotFoundException("Joueur a reveler tuile introuvable"));
        JoueurPartie joueur = trouverJoueur(partie, pseudo);
        //Le challenger révèle d'abord toute sa pile, puis celles des autres joueurs
        PoseTuileEntity pose = tuileDuDessus(manche, revelerJoueur.getPseudo());
        if (pose == null) {
            throw new ConflictException("Le joueur n'a plus de tuile à révéler");
        }
        if (!revelerJoueur.getPseudo().equals(challenger) && tuileDuDessus(manche, challenger) != null){
            throw new ConflictException("Le challenger doit révéler toutes ces tuiles en premier");
        }

        RevelationEntity revelation = new RevelationEntity(joueur, pose.getTuileEntity(), revelerJoueur.getPseudo());
        this.revelationRepository.save(revelation);
        manche.getCoupEntities().add(revelation);
        int objectif = 0;
        EnchereEntity derniere = derniereEnchere(manche);
        if (derniere != null) {
            objectif = derniere.getValeur();
        }
        int fleurs = fleursRevelees(manche);
        String statut = "EN_COURS";
        if (pose.getTuileEntity().getType() == TypeTuile.CRANE) {
            statut = "ECHOUE";
            manche.setEstEnCours(false);
            manche.setEstGagnee(false);
            manche.setTuileEntity(tuileRepository.getTuileEntitiesById(tuilePerdue(partie, challenger)));
        } else if (fleurs == objectif) {
            statut = "REUSSI";
            manche.setEstEnCours(false);
            manche.setEstGagnee(true);
        }
        this.mancheRepository.save(manche);
        //notifier aux joueurs la révélation
        notifierJoueurs(partie, TypeAction.REVELATION, new RevelationNotificationDTO(challenger, revelerJoueurPseudo, pose.getTuileEntity().getId()));
        if (!manche.getEstEnCours()) {
            //notifier la fin de manche + gain ou perte de la manche + perte de la tuile
            notifierJoueurs(partie, TypeAction.MANCHE_TERMINEE, new MancheNotificationDTO(challenger, manche.getEstGagnee(), manche.getEstGagnee() ? null : manche.getTuileEntity().getId()));
            finManche(partie);
        } else {

            if (partie.getJoueursIA().contains(partie.getJoueurCourant())|| (partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().equals(partie.getJoueurCourant())))){
                tourIA(partie);
            }
        }
        return new RevelationData(revelation, objectif, fleurs, statut);
    }

    @Transactional
    public void quitterPartie(Long partieId, String pseudo) throws UnauthorizedException, NotFoundException, ForbiddenException {
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Joueur inexistant"));
        if (partie.getJoueurs().stream().noneMatch(j -> j.getPseudo().equals(pseudo))) {
            throw new NotFoundException("Joueur inexistant");
        }
        if (partie.getGagnant() != null) {
            return;
        }

        //Partie pas encore commencée
        if (partie.getMancheEntities().isEmpty()) {
            partie.getJoueurs().removeIf(j -> j.getPseudo().equals(pseudo));
            if (partie.getJoueurs().size() == partie.getJoueursIA().size()){
                this.partieRepository.delete(partie);
            }
            else {
                this.partieRepository.save(partie);
                notifierJoueurs(
                        partie,
                        TypeAction.JOUEUR_QUITTE,
                        new JoueurNotificationDTO(pseudo)
                );
            }
            return;
        }

        //Partie en cours : l'IA jouera à sa place
        CoupEntity dernier = null;
        for (MancheEntity manche : partie.getMancheEntities()) {
            for (CoupEntity coup : manche.getCoupEntities()) {
                if (dernier == null || coup.getId() > dernier.getId()) {
                    dernier = coup;
                }
            }
        }
        EvenementEntity evenementEntity = new EvenementEntity(pseudo, dernier);
        partie.ajoutEvenementEntity(evenementEntity);
        this.evenementRepository.save(evenementEntity);
        this.partieRepository.save(partie);
        //notifier que le joueur a quitter la partie
        notifierJoueurs(partie, TypeAction.JOUEUR_QUITTE, new JoueurNotificationDTO(pseudo));
    }

    private EnchereEntity derniereEnchere(MancheEntity manche) {
        EnchereEntity derniere = null;
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof EnchereEntity enchere && (derniere == null || enchere.getId() > derniere.getId())) {
                derniere = enchere;
            }
        }
        return derniere;
    }

    private int nombreTuilesPosees(MancheEntity manche) {
        int nombre = 0;
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof PoseTuileEntity) {
                nombre++;
            }
        }
        return nombre;
    }

    private boolean aPasse(MancheEntity manche, String joueur) {
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof PasseEntity && coup.getJoueurEntity() != null && joueur.equals(coup.getJoueurEntity().getPseudo())) {
                return true;
            }
        }
        return false;
    }

    public String joueurCourant(PartieEntity partie){
        String joueurCourant=partie.getJoueurCourant();
        List<JoueurPartie> joueurs =partie.getJoueurs();
        JoueurPartie joueurCourantPartie = trouverJoueur(partie, joueurCourant);
        int pos=joueurs.indexOf(joueurCourantPartie);
        pos=(pos+1)%joueurs.size();
        String prochainJoueur;
        while(tuilePerdue(partie, joueurs.get(pos).getPseudo()) == null||aPasse(partie.getMancheEntities().getLast(),joueurs.get(pos).getPseudo())){
            pos=(pos+1)%joueurs.size();
        }
        prochainJoueur=joueurs.get(pos).getPseudo();
        return prochainJoueur;
    }

    @Transactional
    public void poserUneTuile(Integer tuileId, String pseudo, Long partieId) throws ConflictException, ForbiddenException, NotFoundException, InvalidPayloadException {
        if(tuileId<0 || tuileId>3){
            throw new InvalidPayloadException("Identifiant tuile invalide");
        }
        PartieEntity partie=this.partieRepository.findById(partieId).orElseThrow(()-> new NotFoundException("Partie inexistante"));
        if(!partie.getJoueurCourant().equals(pseudo)){
            throw new ForbiddenException("Ce n'est pas le tour du joueur");
        }
        MancheEntity mancheCourante=partie.getMancheEntities().getLast();
        boolean dejaPosee = mancheCourante.getCoupEntities().stream()
                .filter(coup -> coup instanceof PoseTuileEntity)
                .map(coup -> (PoseTuileEntity) coup)
                .anyMatch(coup ->
                        coup.getTuileEntity().getId().equals(tuileId)
                                && coup.getJoueurEntity().getPseudo().equals(pseudo));
        if(dejaPosee){
            throw new ConflictException("Tuile déjà posée");
        }

        boolean estPerdue=partie.getMancheEntities().stream()
                .anyMatch(manche->manche.getJoueurEntity() != null && manche.getTuileEntity() != null && manche.getJoueurEntity().equals(pseudo)&&
                        manche.getTuileEntity().getId().equals(tuileId));
        if(estPerdue){
            throw new ConflictException("Tuile déjà perdue");
        }

        boolean enchereEnCours=(!(mancheCourante.getCoupEntities().isEmpty()) && (mancheCourante.getCoupEntities().getLast() instanceof EnchereEntity ||
                    mancheCourante.getCoupEntities().getLast() instanceof PasseEntity));
        if(enchereEnCours){
            throw new ConflictException("Enchere en cours");
        }
        TuileEntity tuile=this.tuileRepository.getTuileEntitiesById(tuileId);
        PoseTuileEntity poseTuile = new PoseTuileEntity(trouverJoueur(partie, pseudo),tuile);
        this.poseTuileRepository.save(poseTuile);
        mancheCourante.getCoupEntities().add(poseTuile);

        mancheRepository.save(mancheCourante);
        //notifier de la pose de la tuile
        notifierJoueurs(partie, TypeAction.TUILE_POSEE, new TuileNotificationDTO(pseudo, tuile.getId()));
        prochainJoueur(partie);
    }

    @Transactional
    public void passerSonTour(String pseudo, Long partieId){
        PartieEntity partie=this.partieRepository.findById(partieId).orElseThrow(()-> new NotFoundException("Partie inexistante"));
        if(!partie.getJoueurCourant().equals(pseudo)){
            throw new ForbiddenException("Ce n'est pas le tour du joueur");
        }
        MancheEntity mancheCourante=partie.getMancheEntities().getLast();
        boolean enchereEnCours=(mancheCourante.getCoupEntities().getLast() instanceof EnchereEntity || mancheCourante.getCoupEntities().getLast() instanceof PasseEntity);
        if(!enchereEnCours){
            throw new ConflictException("Aucune enchere en cours");
        }
        PasseEntity passe = new PasseEntity(trouverJoueur(partie, pseudo));
        mancheCourante.getCoupEntities().add(passe);
        this.passeRepository.save(passe);
        mancheRepository.save(mancheCourante);
        //notifier de la pose de la tuile
        notifierJoueurs(partie, TypeAction.JOUEUR_PASSE_TOUR, new JoueurNotificationDTO(pseudo));
        if ( (mancheCourante.getCoupEntities().stream().filter(coup -> coup instanceof PasseEntity).count() +
                partie.getJoueurs().stream().filter(j-> tuilePerdue(partie, j.getPseudo()) == null).count()) == partie.getNbJoueurs() - 1){
            String challenger = joueurCourant(partie);
            mancheCourante.setJoueurEntity(challenger);
            partie.setJoueurCourant(challenger);
            this.mancheRepository.save(mancheCourante);
            this.partieRepository.save(partie);
            notifierJoueurs(partie, TypeAction.FIN_ENCHERE, new JoueurNotificationDTO(challenger));
            if (partie.getJoueursIA().contains(partie.getJoueurCourant()) || partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().equals(partie.getJoueurCourant()))){
                tourIA(partie);
            }
        }
        else {
            prochainJoueur(partie);
        }

    }

    private PoseTuileEntity tuileDuDessus(MancheEntity manche, String joueur) {
        PoseTuileEntity dessus = null;
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof PoseTuileEntity pose && estRevelee(manche, pose) == false
                    && pose.getJoueurEntity() != null && pose.getJoueurEntity().getPseudo().equals(joueur)
                    && (dessus == null || pose.getId() > dessus.getId())) {
                dessus = pose;
            }
        }
        return dessus;
    }

    private boolean estRevelee(MancheEntity manche, PoseTuileEntity pose) {
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof RevelationEntity revelation
                    && revelation.getTuileEntity().getId().equals(pose.getTuileEntity().getId())
                    && revelation.getJoueurEntityReveler().equals(pose.getJoueurEntity().getPseudo())) {
                return true;
            }
        }
        return false;
    }

    private int fleursRevelees(MancheEntity manche) {
        int fleurs = 0;
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof RevelationEntity revelation && revelation.getTuileEntity().getType() == TypeTuile.FLEUR) {
                fleurs++;
            }
        }
        return fleurs;
    }

    private Integer tuilePerdue(PartieEntity partie, String membre) {
        List<Integer> restantes = new ArrayList<>();
        Stream.of(0,1,2,3).forEach(restantes::add);
        for (MancheEntity manche : partie.getMancheEntities()) {
            if (manche.getTuileEntity() != null && manche.getJoueurEntity() != null && manche.getJoueurEntity().equals(membre)) {
                restantes.removeIf(t -> t.equals(manche.getTuileEntity().getId()));
            }
        }
        if (restantes.isEmpty()) {
            return null;
        }
        return restantes.get(random.nextInt(restantes.size()));
    }

    private long getNbManchesGagnees(PartieEntity partie, String joueur) {
        return partie.getMancheEntities().stream()
                .filter(manche -> manche.getEstGagnee() && manche.getJoueurEntity().equals(joueur))
                .count();
    }

    @Transactional
    void finManche(PartieEntity partie){
        String gagnant = getGagnant(partie);
        if (gagnant == null) {
            nouvelleManche(partie);
        } else {
            finPartie(partie, gagnant);
        }
    }

    @Transactional
    void nouvelleManche(PartieEntity partie){
        MancheEntity nouvelleManche = new MancheEntity();
        MancheEntity manche=mancheRepository.save(nouvelleManche);
        partie.ajoutManche(manche);
        if (tuilePerdue(partie, partie.getJoueurCourant()) == null){
            partie.setJoueurCourant(joueurCourant(partie));
        }
        partieRepository.save(partie);
        // Notifier le joueur qui doit jouer
        notifierJoueurs(partie, TypeAction.DEBUT_MANCHE, new JoueurNotificationDTO(partie.getJoueurCourant()));

        if (partie.getJoueursIA().contains(partie.getJoueurCourant())|| (partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().equals(partie.getJoueurCourant())))){
            tourIA(partie);
        }

    }

    public String getGagnant(PartieEntity partie) {

        Optional<JoueurPartie> gagnant = partie.getJoueurs()
                .stream()
                .filter(j -> getNbManchesGagnees(partie, j.getPseudo()) >= 2)
                .findFirst();

        if (gagnant.isPresent()) {
            return gagnant.get().getPseudo();
        }

        List<JoueurPartie> joueursAvecTuiles = partie.getJoueurs()
                .stream()
                .filter(j -> tuilePerdue(partie, j.getPseudo()) != null)
                .toList();

        if (joueursAvecTuiles.size() == 1) {
            return joueursAvecTuiles.getFirst().getPseudo();
        }

        return null;
    }

    public void finPartie(PartieEntity partie, String joueur) {
        if (!partie.getJoueursIA().contains(joueur)) {
            updateUser(joueur, new UpdateScoreDTO(100, 100));
        }
        partie.setGagnantEntity(joueur);
        partie.setMonnaieGagne(100);
        partie.setPointGagne(100);
        partieRepository.save(partie);
        //Notifier le gagnant
        notifierJoueurs(partie, TypeAction.PARTIE_TERMINEE, new GagnantNotificationDTO(joueur, 100, 100));
    }

    @Transactional
    public void prochainJoueur(PartieEntity partie){
        String prochainJoueur = joueurCourant(partie);
        partie.setJoueurCourant(prochainJoueur);
        partieRepository.save(partie);
        // Notifier le nouveau joueur courant
        notifierJoueurs(partie, TypeAction.PROCHAIN_JOUEUR, new JoueurNotificationDTO(prochainJoueur));
        if (partie.getJoueursIA().contains(prochainJoueur)|| (partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().equals(prochainJoueur)))){
            // A remplacer par la fonction pour faire jouer une IA
            tourIA(partie);
        }
    }

    @Transactional
    public void tourIA(PartieEntity partie){
        MancheEntity manche = partie.getMancheEntities().getLast();
        List<Integer> tuiles = Stream.of(0,1,2,3).filter(tuileId ->
                manche.getCoupEntities().stream().noneMatch(coup -> coup instanceof PoseTuileEntity
                        && ((PoseTuileEntity) coup).getTuileEntity().getId().equals(tuileId)
                        && coup.getJoueurEntity().getPseudo().equals(partie.getJoueurCourant()))
                && partie.getMancheEntities().stream()
                        .noneMatch(m -> m.getEstGagnee() != null && !m.getEstGagnee()
                        && m.getJoueurEntity().equals(partie.getJoueurCourant())
                        && m.getTuileEntity().getId().equals(tuileId))).toList();
        long nbTuiles = manche.getCoupEntities().stream().filter(coup -> coup instanceof PoseTuileEntity).count();
        EnchereEntity enchere = derniereEnchere(manche);
        boolean aPoserCrane = manche.getCoupEntities().stream().anyMatch(coup -> coup instanceof PoseTuileEntity && ((PoseTuileEntity) coup).getTuileEntity().getId() == 0 && coup.getJoueurEntity().getPseudo().equals(partie.getJoueurCourant()));
        boolean premierTour = manche.getCoupEntities().stream().noneMatch(coup -> coup.getJoueurEntity().getPseudo().equals(partie.getJoueurCourant()));
        EtatIA etat = new EtatIA(partie.getJoueurCourant(), derniereEnchere(manche) != null, tuiles, (int) nbTuiles, enchere != null ? enchere.getValeur() : 0, !aPoserCrane, manche.getJoueurEntity() != null, partie.getJoueurs().stream().filter(j -> tuileDuDessus(manche, j.getPseudo()) != null).map(JoueurPartie::getPseudo).toList(), premierTour);
        DecisionIA decisionIA = this.iaService.decider(etat);
        switch (decisionIA.getAction()){
            case POSER_TUILE -> {
                poserUneTuile(decisionIA.getValeur(), partie.getJoueurCourant(), partie.getId());
                break;
            }
            case ENCHERIR, SURENCHERIR -> {
                EnchereEntity enchereEntity = new EnchereEntity(decisionIA.getValeur());
                enchereEntity.setJoueurEntity(trouverJoueur(partie, partie.getJoueurCourant()));
                encherir(partie.getId(), partie.getJoueurCourant(), enchereEntity);
                break;
            }
            case SE_RETIRER -> {
                passerSonTour(partie.getJoueurCourant(), partie.getId());
                break;
            }
            case REVELATION -> {
                revelerTuile(partie.getId(), partie.getJoueurCourant(), decisionIA.getPseudoAReveler());
                break;
            }
        }

    }

    // A remplacer par la notification par websocket
    public <T> void notifierJoueurs(PartieEntity partie, TypeAction typeAction, T donnees){
        NotificationDTO<T> notification = new NotificationDTO<>(
                typeAction,
                donnees
        );

        notificationService.notifierPartie(partie.getId(), notification);
    }

    private MancheEntity getLastManche(PartieEntity partie) throws NotFoundException {
        if (partie.getMancheEntities().isEmpty()){
            throw new NotFoundException("Manche introuvable");
        }
        return partie.getMancheEntities().getLast();
    }

    private JoueurPartie trouverJoueur(PartieEntity partie, String pseudo) {
        return partie.getJoueurs().stream()
                .filter(j -> j.getPseudo().equals(pseudo)).findFirst().orElse(null);
    }

    private MembreDetailResponseDTO getMembreDetail(String pseudo) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/internal/membres/" + pseudo)
                        .build())
                .retrieve()
                .bodyToMono(MembreDetailResponseDTO.class)
                .block();
    }
    private void updateUser(String pseudo, UpdateScoreDTO dto) {

        webClient.patch()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/internal/membres/" + pseudo + "/score")
                        .build())
                .bodyValue(dto)
                .retrieve()
                .toBodilessEntity()
                .block();
    }

    public List<PartieEntity> consulterHistorique(String pseudo) {
        return partieRepository.findTop5ByJoueurs_PseudoAndGagnantEntityIsNotNullOrderByDateDesc(pseudo);
    }

    public long partiesGagner(String pseudo) {
        return partieRepository.findAll().stream().filter(p -> p.getGagnant() != null
                && p.getGagnant().equals(pseudo)).count();
    }

    @Transactional
    public void demarrer(PartieEntity partie) {
        if (!partie.getMancheEntities().isEmpty()) {
            return;
        }
        partie.setJoueurCourant(
                partie.getJoueurs().getFirst().getPseudo()
        );

        partieRepository.save(partie);

        notifierJoueurs(
                partie,
                TypeAction.DEBUT_PARTIE,
                new JoueurNotificationDTO(
                        partie.getJoueurCourant()
                )
        );
        nouvelleManche(partie);

    }
}
