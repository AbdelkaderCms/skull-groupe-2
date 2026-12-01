package Services;
import DTOs.CreerPartieDTO;
import Entities.*;
import Exceptions.InvalidPayloadException;
import Repositories.JoueurRepository;
import Repositories.PartieRepository;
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
    public GameService(JoueurRepository joueurRepository, PartieRepository partieRepository) {
        this.joueurRepository = joueurRepository;
        this.partieRepository = partieRepository;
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
            if (coup instanceof PasseEntity && coup.getMembreEntity() != null && coup.getMembreEntity().getId().equals(joueur.getId())) {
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

}
