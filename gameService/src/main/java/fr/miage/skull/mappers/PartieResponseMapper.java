package fr.miage.skull.mappers;

import fr.miage.skull.DTOs.HistoriquePartieDTO;
import fr.miage.skull.DTOs.JoueurResponseDTO;
import fr.miage.skull.DTOs.PartieResponseDTO;
import fr.miage.skull.DTOs.ResultatMancheDTO;
import fr.miage.skull.Entities.EnchereEntity;
import fr.miage.skull.Entities.MancheEntity;
import fr.miage.skull.Entities.PartieEntity;
import fr.miage.skull.Models.JoueurPartie;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PartieResponseMapper {
    public PartieResponseDTO toDto(PartieEntity entity){
        if(entity==null){
            return null;
        }
        List<JoueurPartie> joueurListe= entity.getJoueurs();
        List<JoueurResponseDTO> joueurListeResponse = new ArrayList<>();
        for (JoueurPartie joueur : joueurListe) {
            joueurListeResponse.add(new JoueurResponseDTO(joueur.getPseudo(), !entity.getJoueursIA().contains(joueur.getPseudo())));
        }
        return new PartieResponseDTO(entity.getId(),joueurListeResponse,entity.getNbJoueurs(), entity.getJoueursIA().size());
    }

    public List<PartieResponseDTO> toDto(List<PartieEntity> entities){
        return entities.stream().map(this::toDto).toList();
    }

    public HistoriquePartieDTO toHistoriqueDto(PartieEntity partie, String pseudoCourant) {
        if (partie == null) {
            return null;
        }
        String gagnant = partie.getGagnant();

        // Pseudos de tous les joueurs de la partie, triés pour avoir un ordre stable
        List<JoueurResponseDTO> joueurs = new ArrayList<>();
        if (partie.getJoueurs() != null) {
            for (JoueurPartie joueur : partie.getJoueurs()) {
                joueurs.add(new JoueurResponseDTO(joueur.getPseudo(), !partie.getJoueursIA().contains(joueur.getPseudo())));
            }
        }

        // Défis gagnés par le joueur courant : manches où il est le challenger et où le défi est gagné
        int nbDefisGagnes = 0;
        List<ResultatMancheDTO> manches = new ArrayList<>();
        if (partie.getMancheEntities() != null) {
            for (MancheEntity manche : partie.getMancheEntities()) {
                String challenger = manche.getJoueurEntity();
                if (Boolean.TRUE.equals(manche.getEstGagnee()) && challenger != null
                        && pseudoCourant.equals(challenger)) {
                    nbDefisGagnes++;
                }
            }
            for (int i = 0; i < partie.getMancheEntities().size(); i++){
                MancheEntity manche = partie.getMancheEntities().get(i);
                EnchereEntity enchere = (EnchereEntity) manche.getCoupEntities().stream().filter(coup -> coup instanceof EnchereEntity)
                        .max((coup1, coup2) -> {
                            EnchereEntity enchereEntity1 = (EnchereEntity) coup1;
                            EnchereEntity enchereEntity2 = (EnchereEntity) coup2;
                            return Integer.compare(enchereEntity1.getValeur(), enchereEntity2.getValeur());
                        }).orElse(null);
                ResultatMancheDTO mancheResultat = new ResultatMancheDTO(manche.getId(), i, manche.getJoueurEntity(),
                        enchere.getValeur(), manche.getEstGagnee(), manche.getEstGagnee() ? null : manche.getTuileEntity().getType().name());
                manches.add(mancheResultat);
            }
        }



        return new HistoriquePartieDTO(partie.getId(), partie.getDate(), partie.getNbJoueurs(), partie.getJoueursIA().size(),
                partie.getGagnant(), joueurs, nbDefisGagnes, partie.getPointGagne(), partie.getMonnaieGagne(),manches);
    }
}
