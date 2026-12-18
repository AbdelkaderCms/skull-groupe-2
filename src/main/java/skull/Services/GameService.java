package skull.Services;
import skull.DTOs.CreerPartieDTO;
import skull.DTOs.NotificationDTO;
import skull.DTOs.NotificationDTOs.*;
import skull.DTOs.TypeAction;
import skull.Entities.*;
import skull.Exceptions.*;
import skull.Models.DecisionIA;
import skull.Models.EtatIA;
import skull.Models.EtatMancheData;
import skull.Models.RevelationData;
import skull.Repositories.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Stream;

@Service
public class GameService {

    private final List<String> iaListe = new ArrayList<>(List.of("AliceIA", "BobIA", "CharlyIA", "DavidIA", "EmmaIA"));
    private  final JoueurRepository joueurRepository;
    private final PartieRepository partieRepository;
    private final TuileRepository tuileRepository;
    private final MembreRepository membreRepository;
    private final MancheRepository mancheRepository;
    private final EnchereRepository enchereRepository;
    private final EvenementRepository evenementRepository;
    private final SetRepository setRepository;
    private final RevelationRepository revelationRepository;
    private final NotificationService notificationService;
    private final IAService iaService;
    private final Random random = new Random();
    private final PoseTuileRepository poseTuileRepository;
    private final PasseRepository passeRepository;
    public GameService(JoueurRepository joueurRepository, PartieRepository partieRepository, MembreRepository membreRepository, MancheRepository mancheRepository,
                       EnchereRepository enchereRepository, EvenementRepository evenementRepository, SetRepository setRepository,
                       RevelationRepository revelationRepository, TuileRepository tuileRepository, NotificationService notificationService, IAService iaService, PoseTuileRepository poseTuileRepository,
                       PasseRepository passeRepository) {

        this.joueurRepository = joueurRepository;
        this.partieRepository = partieRepository;
        this.membreRepository = membreRepository;
        this.mancheRepository = mancheRepository;
        this.enchereRepository = enchereRepository;
        this.evenementRepository = evenementRepository;
        this.tuileRepository = tuileRepository;
        this.setRepository = setRepository;
        this.revelationRepository = revelationRepository;
        this.notificationService = notificationService;
        this.iaService = iaService;
        this.poseTuileRepository = poseTuileRepository;
        this.passeRepository = passeRepository;
    }


    @Transactional
    public PartieEntity creePartie(CreerPartieDTO dto, String pseudo) throws InvalidPayloadException {
        if(dto.getNbJoueurs()>6 || dto.getNbJoueurs()<3){
            throw new InvalidPayloadException("Nombre de joueurs invalide");
        }
        if(dto.getNbIA()>(dto.getNbJoueurs()-1)|| dto.getNbIA()<0){
            throw new InvalidPayloadException("Nombre d'IA invalide");
        }
        PartieEntity partieEntity=new PartieEntity(dto.getNbJoueurs(),dto.getNbIA());
        for(int i=0;i<dto.getNbIA();i++){
            partieEntity.ajoutJoueur(this.joueurRepository.getJoueurEntitiesByPseudo(this.iaListe.get(i)));
        }
        partieEntity.ajoutJoueur(this.joueurRepository.getJoueurEntitiesByPseudo(pseudo));
        this.partieRepository.save(partieEntity);
        if (partieEntity.getJoueurs().size() == partieEntity.getNbJoueurs()) {
            //notifier aux joueurs debut de partie
            partieEntity.setJoueurCourant(partieEntity.getJoueurs().getFirst());
            this.partieRepository.save(partieEntity);
            notifierJoueurs(partieEntity, TypeAction.DEBUT_PARTIE, new JoueurNotificationDTO(partieEntity.getJoueurCourant().getPseudo()));
            nouvelleManche(partieEntity);
        }
        return partieEntity;
    }

    public List<PartieEntity> consulterToutesParties(){
        return this.partieRepository.findAll().stream()
                .filter(partie -> partie.getMancheEntities() != null || partie.getMancheEntities().isEmpty())
                .toList();
    }

    public PartieEntity consulterPartie(Long id) throws NotFoundException{
        return this.partieRepository.findById(id).orElseThrow(() -> new NotFoundException("Partie introuvable"));
    }

    @Transactional
    public void rejoindrePartie(Long partieId, String pseudo) throws UnauthorizedException, NotFoundException, ConflictException {
        MembreEntity membre = trouverMembre(pseudo);
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Partie inexistante"));

        if (partie.getJoueurs().stream().anyMatch(j -> j.getId().equals(membre.getId()))) {
            return;
        }
        if (partie.getMancheEntities().isEmpty() == false) {
            throw new ConflictException("Partie en cours");
        }
        if (partie.getJoueurs().size() >= partie.getNbJoueurs()) {
            throw new ConflictException("Partie complète");
        }

        //Motifs : set courant du membre, sinon un set au hasard
        SetEntity set = membre.getSetEntity();
        if (set == null) {
            List<SetEntity> sets = this.setRepository.findAll();
            if (sets.isEmpty() == false) {
                set = sets.get(random.nextInt(sets.size()));
            }
        }
        membre.setSetEntity(set);

        partie.ajoutJoueur(membre);
        this.partieRepository.save(partie);
        notifierJoueurs(partie, TypeAction.JOUEUR_REJOINT, new JoueurNotificationDTO(membre.getPseudo()));
        if (partie.getJoueurs().size() == partie.getNbJoueurs()) {
            //notifier aux joueurs debut de partie
            partie.setJoueurCourant(partie.getJoueurs().getFirst());
            this.partieRepository.save(partie);
            notifierJoueurs(partie, TypeAction.DEBUT_PARTIE, new JoueurNotificationDTO(partie.getJoueurCourant().getPseudo()));
            nouvelleManche(partie);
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
        if (enchere.getValeur() == null || enchere.getJoueurEntity().getId() == null) {
            throw new InvalidPayloadException("Champs invalides ou manquants");
        }
        JoueurEntity membre = trouverJoueur(pseudo);
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Partie ou manche introuvable"));
        MancheEntity manche = getLastManche(partie);

        EnchereEntity derniere = derniereEnchere(manche);
        int enchereCourante = 0;
        if (derniere != null) {
            enchereCourante = derniere.getValeur();
        }
        int tuilesPosees = nombreTuilesPosees(manche);
        boolean possible = enchere.getJoueurEntity().getId().equals(membre.getId())
                && partie.getJoueurs().stream().anyMatch(j -> j.getId().equals(membre.getId()))
                && aPasse(manche, membre) == false
                && Boolean.TRUE.equals(manche.getEstEnCours())
                && manche.getJoueurEntity() == null
                && partie.getJoueurCourant() != null && partie.getJoueurCourant().getId().equals(membre.getId())
                && enchere.getValeur() > enchereCourante && enchere.getValeur() <= tuilesPosees;
        if (possible == false) {
            throw new ConflictException("Enchère impossible");
        }

        enchere.setJoueurEntity(membre);
        this.enchereRepository.save(enchere);
        manche.getCoupEntities().add(enchere);

        notifierJoueurs(partie, TypeAction.ENCHERIR, new EnchereNotificationDTO(membre.getPseudo(), enchere.getValeur()));

        //Fin des enchères
        if (enchere.getValeur() == tuilesPosees) {
            manche.setJoueurEntity(membre);
            // notifier du challenger
            notifierJoueurs(partie, TypeAction.FIN_ENCHERE, new JoueurNotificationDTO(membre.getPseudo()));
        } else {
            prochainJoueur(partie);
        }
        this.mancheRepository.save(manche);
        if (enchere.getValeur() == tuilesPosees && (partie.getJoueurCourant() instanceof IAEntity || (partie.getJoueurCourant() instanceof MembreEntity && partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().getId().equals(partie.getJoueurCourant().getId()))))){
            tourIA(partie);
        }
        return new EtatMancheData(manche, enchere);
    }

    @Transactional
    public RevelationData revelerTuile(Long partieId, String pseudo, String revelerJoueurPseudo) throws UnauthorizedException, NotFoundException, ConflictException {
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Partie ou manche introuvable"));
        MancheEntity manche = getLastManche(partie);

        JoueurEntity challenger = manche.getJoueurEntity();
        if (Boolean.TRUE.equals(manche.getEstEnCours()) == false || challenger == null
                || challenger.getPseudo().equals(pseudo) == false) {
            throw new ConflictException("Révélation impossible");
        }
        JoueurEntity revelerJoueur = partie.getJoueurs().stream()
                .filter(joueur -> joueur.getPseudo().equals(revelerJoueurPseudo))
                .findFirst().orElseThrow(() -> new NotFoundException("Joueur a reveler tuile introuvable"));
        //Le challenger révèle d'abord toute sa pile, puis celles des autres joueurs
        PoseTuileEntity pose = tuileDuDessus(manche, revelerJoueur);
        if (pose == null) {
            throw new ConflictException("Le joueur n'a plus de tuile à révéler");
        }
        if (!revelerJoueur.getId().equals(challenger.getId()) && tuileDuDessus(manche, challenger) != null){
            throw new ConflictException("Le challenger doit révéler toutes ces tuiles en premier");
        }

        RevelationEntity revelation = new RevelationEntity(challenger, pose.getTuileEntity(), pose.getJoueurEntity());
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
            manche.setTuileEntity(tuilePerdue(partie, challenger));
        } else if (fleurs == objectif) {
            statut = "REUSSI";
            manche.setEstEnCours(false);
            manche.setEstGagnee(true);
        }
        this.mancheRepository.save(manche);
        //notifier aux joueurs la révélation
        notifierJoueurs(partie, TypeAction.REVELATION, new RevelationNotificationDTO(challenger.getPseudo(), revelerJoueurPseudo, pose.getTuileEntity().getId()));
        if (!manche.getEstEnCours()) {
            //notifier la fin de manche + gain ou perte de la manche + perte de la tuile
            notifierJoueurs(partie, TypeAction.MANCHE_TERMINEE, new MancheNotificationDTO(challenger.getPseudo(), manche.getEstGagnee(), manche.getEstGagnee() ? null : manche.getTuileEntity().getId()));
            finManche(partie);
        } else {
            if (partie.getJoueurCourant() instanceof IAEntity || (partie.getJoueurCourant() instanceof MembreEntity && partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().getId().equals(partie.getJoueurCourant().getId())))){
                tourIA(partie);
            }
        }
        return new RevelationData(revelation, objectif, fleurs, statut);
    }

    @Transactional
    public void quitterPartie(Long partieId, String pseudo) throws UnauthorizedException, NotFoundException, ForbiddenException {
        MembreEntity membre = trouverMembre(pseudo);
        PartieEntity partie = this.partieRepository.findById(partieId)
                .orElseThrow(() -> new NotFoundException("Joueur inexistant"));
        if (partie.getJoueurs().stream().noneMatch(j -> j.getId().equals(membre.getId()))) {
            throw new NotFoundException("Joueur inexistant");
        }
        if (partie.getGagnant() != null) {
            return;
        }

        //Partie pas encore commencée
        if (partie.getMancheEntities().isEmpty()) {
            partie.getJoueurs().removeIf(j -> j.getId().equals(membre.getId()));
            if (partie.getJoueurs().size() == partie.getNbIA()){
                this.partieRepository.delete(partie);
            }
            else {
                this.partieRepository.save(partie);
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
        EvenementEntity evenementEntity = new EvenementEntity(membre, dernier);
        partie.ajoutEvenementEntity(evenementEntity);
        this.evenementRepository.save(evenementEntity);
        this.partieRepository.save(partie);
        //notifier que le joueur a quitter la partie
        notifierJoueurs(partie, TypeAction.JOUEUR_QUITTE, new JoueurNotificationDTO(membre.getPseudo()));
    }

    private MembreEntity trouverMembre(String pseudo) throws UnauthorizedException {
        if (!this.membreRepository.existsByPseudo(pseudo)) {
            throw new UnauthorizedException("Joueur inexistant");
        }
        return this.membreRepository.findByPseudo(pseudo).get();
    }

    private JoueurEntity trouverJoueur(String pseudo) throws UnauthorizedException {
        if (!this.joueurRepository.existsByPseudo(pseudo)) {
            throw new UnauthorizedException("Joueur inexistant");
        }
        return this.joueurRepository.findByPseudo(pseudo).get();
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

    private boolean aPasse(MancheEntity manche, JoueurEntity joueur) {
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof PasseEntity && coup.getJoueurEntity() != null && coup.getJoueurEntity().getId().equals(joueur.getId())) {
                return true;
            }
        }
        return false;
    }

    public JoueurEntity joueurCourant(PartieEntity partie){
        JoueurEntity joueurCourant=partie.getJoueurCourant();
        List<JoueurEntity> joueurs =partie.getJoueurs();
        int pos=joueurs.indexOf(joueurCourant);
        pos=(pos+1)%joueurs.size();
        JoueurEntity prochainJoueur;
        while(tuilePerdue(partie, joueurs.get(pos)) == null||aPasse(partie.getMancheEntities().getLast(),joueurs.get(pos))){
            pos=(pos+1)%joueurs.size();
        }
        prochainJoueur=joueurs.get(pos);
        return prochainJoueur;
    }

    @Transactional
    public void poserUneTuile(Integer tuileId, String pseudo, Long partieId) throws ConflictException, ForbiddenException, NotFoundException, InvalidPayloadException {
        if(tuileId<0 || tuileId>3){
            throw new InvalidPayloadException("Identifiant tuile invalide");
        }
        PartieEntity partie=this.partieRepository.findById(partieId).orElseThrow(()-> new NotFoundException("Partie inexistante"));
        if(!partie.getJoueurCourant().getPseudo().equals(pseudo)){
            throw new ForbiddenException("Ce n'est pas le tour du joueur");
        }
        System.out.println(partie.getMancheEntities().stream().map(e -> e.getId()).toList());
        MancheEntity mancheCourante=partie.getMancheEntities().getLast();
        System.out.println("mancheID: " + mancheCourante.getId());
        System.out.println(mancheCourante.getCoupEntities());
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
                .anyMatch(manche->manche.getJoueurEntity() != null && manche.getTuileEntity() != null && manche.getJoueurEntity().getPseudo().equals(pseudo)&&
                        manche.getTuileEntity().getId().equals(tuileId));
        if(estPerdue){
            throw new ConflictException("Tuile déjà perdue");
        }

        boolean enchereEnCours=(!(mancheCourante.getCoupEntities().isEmpty()) && (mancheCourante.getCoupEntities().getLast() instanceof EnchereEntity ||
                    mancheCourante.getCoupEntities().getLast() instanceof PasseEntity));
        if(enchereEnCours){
            throw new ConflictException("Enchere en cours");
        }
        JoueurEntity joueur=this.joueurRepository.getJoueurEntitiesByPseudo(pseudo);
        TuileEntity tuile=this.tuileRepository.getTuileEntitiesById(tuileId);
        PoseTuileEntity poseTuile = new PoseTuileEntity(joueur,tuile);
        this.poseTuileRepository.save(poseTuile);
        mancheCourante.getCoupEntities().add(poseTuile);

        mancheRepository.save(mancheCourante);
        //notifier de la pose de la tuile
        notifierJoueurs(partie, TypeAction.TUILE_POSEE, new TuileNotificationDTO(joueur.getPseudo(), tuile.getId()));
        prochainJoueur(partie);
    }

    @Transactional
    public void passerSonTour(String pseudo, Long partieId){
        PartieEntity partie=this.partieRepository.findById(partieId).orElseThrow(()-> new NotFoundException("Partie inexistante"));
        if(!partie.getJoueurCourant().getPseudo().equals(pseudo)){
            throw new ForbiddenException("Ce n'est pas le tour du joueur");
        }
        MancheEntity mancheCourante=partie.getMancheEntities().getLast();
        boolean enchereEnCours=(mancheCourante.getCoupEntities().getLast() instanceof EnchereEntity || mancheCourante.getCoupEntities().getLast() instanceof PasseEntity);
        if(!enchereEnCours){
            throw new ConflictException("Aucune enchere en cours");
        }
        JoueurEntity joueur=this.joueurRepository.getJoueurEntitiesByPseudo(pseudo);
        PasseEntity passe = new PasseEntity(joueur);
        mancheCourante.getCoupEntities().add(passe);
        this.passeRepository.save(passe);
        mancheRepository.save(mancheCourante);
        //notifier de la pose de la tuile
        notifierJoueurs(partie, TypeAction.JOUEUR_PASSE_TOUR, new JoueurNotificationDTO(joueur.getPseudo()));
        if ( (mancheCourante.getCoupEntities().stream().filter(coup -> coup instanceof PasseEntity).count() +
                partie.getJoueurs().stream().filter(j-> tuilePerdue(partie, j) == null).count()) == partie.getNbJoueurs() - 1){
            JoueurEntity challenger = joueurCourant(partie);
            mancheCourante.setJoueurEntity(challenger);
            partie.setJoueurCourant(challenger);
            this.mancheRepository.save(mancheCourante);
            this.partieRepository.save(partie);
            notifierJoueurs(partie, TypeAction.FIN_ENCHERE, new JoueurNotificationDTO(challenger.getPseudo()));
            if (partie.getJoueurCourant() instanceof IAEntity || (partie.getJoueurCourant() instanceof MembreEntity && partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().getId().equals(partie.getJoueurCourant().getId())))){
                tourIA(partie);
            }
        }
        else {
            prochainJoueur(partie);
        }

    }

    private PoseTuileEntity tuileDuDessus(MancheEntity manche, JoueurEntity joueur) {
        PoseTuileEntity dessus = null;
        for (CoupEntity coup : manche.getCoupEntities()) {
            if (coup instanceof PoseTuileEntity pose && estRevelee(manche, pose) == false
                    && pose.getJoueurEntity() != null && pose.getJoueurEntity().getId().equals(joueur.getId())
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
                    && revelation.getJoueurEntityReveler().getId().equals(pose.getJoueurEntity().getId())) {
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

    private TuileEntity tuilePerdue(PartieEntity partie, JoueurEntity membre) {
        if (membre.getSetEntity() == null) {
            return null;
        }
        List<TuileEntity> restantes = new ArrayList<>(membre.getSetEntity().getTuileEntities());
        for (MancheEntity manche : partie.getMancheEntities()) {
            if (manche.getTuileEntity() != null && manche.getJoueurEntity() != null && manche.getJoueurEntity().getId().equals(membre.getId())) {
                restantes.removeIf(t -> t.getId().equals(manche.getTuileEntity().getId()));
            }
        }
        if (restantes.isEmpty()) {
            return null;
        }
        return restantes.get(random.nextInt(restantes.size()));
    }

    private long getNbManchesGagnees(PartieEntity partie, JoueurEntity joueur) {
        return partie.getMancheEntities().stream()
                .filter(manche -> manche.getEstGagnee() && manche.getJoueurEntity() == joueur)
                .count();
    }

    @Transactional
    void finManche(PartieEntity partie){
        JoueurEntity gagnant = getGagnant(partie);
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
        System.out.println("nouvelle mancheID: " + manche.getId());
        partie.ajoutManche(manche);
        if (tuilePerdue(partie, partie.getJoueurCourant()) == null){
            partie.setJoueurCourant(joueurCourant(partie));
        }
        partieRepository.save(partie);
        // Notifier le joueur qui doit jouer
        notifierJoueurs(partie, TypeAction.DEBUT_MANCHE, new JoueurNotificationDTO(partie.getJoueurCourant().getPseudo()));

        if (partie.getJoueurCourant() instanceof IAEntity || (partie.getJoueurCourant() instanceof MembreEntity && partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().getId().equals(partie.getJoueurCourant().getId())))){
            tourIA(partie);
        }

    }

    public JoueurEntity getGagnant(PartieEntity partie) {

        Optional<JoueurEntity> gagnant = partie.getJoueurs()
                .stream()
                .filter(j -> getNbManchesGagnees(partie, j) >= 2)
                .findFirst();

        if (gagnant.isPresent()) {
            return gagnant.get();
        }

        List<JoueurEntity> joueursAvecTuiles = partie.getJoueurs()
                .stream()
                .filter(j -> tuilePerdue(partie, j) != null)
                .toList();

        if (joueursAvecTuiles.size() == 1) {
            return joueursAvecTuiles.getFirst();
        }

        return null;
    }

    public void finPartie(PartieEntity partie, JoueurEntity joueur) {
        if (!(joueur instanceof IAEntity)) {
            MembreEntity membre = (MembreEntity) joueur;
            membre.setMonnaie(membre.getMonnaie() + 100);
            membre.setPoints(membre.getPoints() + 100);
            membreRepository.save(membre);
        }
        partie.setGagnantEntity(joueur);
        partie.setMonnaieGagne(100);
        partie.setPointGagne(100);
        partieRepository.save(partie);
        //Notifier le gagnant
        notifierJoueurs(partie, TypeAction.PARTIE_TERMINEE, new GagnantNotificationDTO(joueur.getPseudo(), 100, 100));
    }

    @Transactional
    public void prochainJoueur(PartieEntity partie){
        JoueurEntity prochainJoueur = joueurCourant(partie);
        partie.setJoueurCourant(prochainJoueur);
        partieRepository.save(partie);
        // Notifier le nouveau joueur courant
        notifierJoueurs(partie, TypeAction.PROCHAIN_JOUEUR, new JoueurNotificationDTO(prochainJoueur.getPseudo()));
        if (prochainJoueur instanceof IAEntity || (prochainJoueur instanceof MembreEntity && partie.getEvenementEntities().stream().anyMatch(evenement -> evenement.getMembreEntity().getId().equals(prochainJoueur.getId())))){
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
                        && coup.getJoueurEntity().getPseudo().equals(partie.getJoueurCourant().getPseudo()))
                && partie.getMancheEntities().stream()
                        .noneMatch(m -> m.getEstGagnee() != null && !m.getEstGagnee()
                        && m.getJoueurEntity().getPseudo().equals(partie.getJoueurCourant().getPseudo())
                        && m.getTuileEntity().getId().equals(tuileId))).toList();
        long nbTuiles = manche.getCoupEntities().stream().filter(coup -> coup instanceof PoseTuileEntity).count();
        EnchereEntity enchere = derniereEnchere(manche);
        boolean aPoserCrane = manche.getCoupEntities().stream().anyMatch(coup -> coup instanceof PoseTuileEntity && ((PoseTuileEntity) coup).getTuileEntity().getId() == 0 && coup.getJoueurEntity().getPseudo().equals(partie.getJoueurCourant().getPseudo()));
        boolean premierTour = manche.getCoupEntities().stream().noneMatch(coup -> coup.getJoueurEntity().getPseudo().equals(partie.getJoueurCourant().getPseudo()));
        EtatIA etat = new EtatIA(partie.getJoueurCourant().getPseudo(), derniereEnchere(manche) != null, tuiles, (int) nbTuiles, enchere != null ? enchere.getValeur() : 0, !aPoserCrane, manche.getJoueurEntity() != null, partie.getJoueurs().stream().filter(j -> tuileDuDessus(manche, j) != null).map(JoueurEntity::getPseudo).toList(), premierTour);
        DecisionIA decisionIA = this.iaService.decider(etat);
        switch (decisionIA.getAction()){
            case POSER_TUILE -> {
                poserUneTuile(decisionIA.getValeur(), partie.getJoueurCourant().getPseudo(), partie.getId());
                break;
            }
            case ENCHERIR, SURENCHERIR -> {
                EnchereEntity enchereEntity = new EnchereEntity(decisionIA.getValeur());
                enchereEntity.setJoueurEntity(partie.getJoueurCourant());
                encherir(partie.getId(), partie.getJoueurCourant().getPseudo(), enchereEntity);
                break;
            }
            case SE_RETIRER -> {
                passerSonTour(partie.getJoueurCourant().getPseudo(), partie.getId());
                break;
            }
            case REVELATION -> {
                revelerTuile(partie.getId(), partie.getJoueurCourant().getPseudo(), decisionIA.getPseudoAReveler());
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
}
