package Services;
import DTOs.CreerPartieDTO;
import Entities.*;
import Exceptions.ConflictException;
import Exceptions.ForbiddenException;
import Exceptions.InvalidPayloadException;
import Exceptions.NotFoundException;
import Repositories.JoueurRepository;
import Repositories.MancheRepository;
import Repositories.PartieRepository;
import Repositories.TuileRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class GameService {
    private final List<String> iaListe = new ArrayList<>(List.of("AliceIA", "BobIA", "CharlyIA", "DavidIA", "EmmaIA"));
    private  final JoueurRepository joueurRepository;
    private final PartieRepository partieRepository;
    private final TuileRepository tuileRepository;
    private final MancheRepository mancheRepository;
    public GameService(JoueurRepository joueurRepository, PartieRepository partieRepository, TuileRepository tuileRepository, MancheRepository mancheRepository) {
        this.joueurRepository = joueurRepository;
        this.partieRepository = partieRepository;
        this.tuileRepository=tuileRepository;
        this.mancheRepository=mancheRepository;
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
        return partieEntity;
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
        while(joueurs.get(pos).getSetEntity().getTuileEntities().isEmpty()||aPasse(partie.getMancheEntities().getLast(),joueurs.get(pos))){
            pos=(pos+1)%joueurs.size();
        }
        prochainJoueur=joueurs.get(pos);
        return prochainJoueur;
    }

    public void poserUneTuile(Integer tuileId, String pseudo, Long partieId) throws ConflictException, ForbiddenException, NotFoundException, InvalidPayloadException {
        if(tuileId<0 || tuileId>3){
            throw new InvalidPayloadException("Identifiant tuile invalide");
        }
        PartieEntity partie=this.partieRepository.findById(partieId).orElseThrow(()-> new NotFoundException("Partie inexistante"));
        if(!joueurCourant(partie).getPseudo().equals(pseudo)){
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
                .anyMatch(manche->manche.getJoueurEntity().getPseudo().equals(pseudo)&&
                        manche.getTuileEntity().getId().equals(tuileId));
        if(estPerdue){
            throw new ConflictException("Tuile déjà perdue");
        }

        boolean enchereEnCours=mancheCourante.getCoupEntities().getLast() instanceof EnchereEntity;
        if(enchereEnCours){
            throw new ConflictException("Enchere en cours");
        }
        JoueurEntity joueur=this.joueurRepository.getJoueurEntitiesByPseudo(pseudo);
        TuileEntity tuile=this.tuileRepository.getTuileEntitiesById(tuileId);

        mancheCourante.getCoupEntities().add(new PoseTuileEntity(joueur,tuile));

        mancheRepository.save(mancheCourante);
    }

    public void passerSonTour(String pseudo, Long partieId){
        PartieEntity partie=this.partieRepository.findById(partieId).orElseThrow(()-> new NotFoundException("Partie inexistante"));
        if(!joueurCourant(partie).getPseudo().equals(pseudo)){
            throw new ForbiddenException("Ce n'est pas le tour du joueur");
        }
        MancheEntity mancheCourante=partie.getMancheEntities().getLast();
        boolean enchereEnCours=mancheCourante.getCoupEntities().getLast() instanceof EnchereEntity;
        if(!enchereEnCours){
            throw new ConflictException("Aucune enchere en cours");
        }
        JoueurEntity joueur=this.joueurRepository.getJoueurEntitiesByPseudo(pseudo);
        mancheCourante.getCoupEntities().add(new PasseEntity(joueur));
        mancheRepository.save(mancheCourante);

    }
}
