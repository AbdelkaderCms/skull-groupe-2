package skull.Mappers;

import skull.DTOs.HistoriquePartieDTO;
import skull.DTOs.JoueurResponseDTO;
import skull.DTOs.ResultatMancheDTO;
import skull.DTOs.ScoreDTO;
import skull.Entities.*;
import skull.Models.JoueurData;
import skull.Models.ScoreData;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Mapper du Ladder : convertit les entités et les données en DTO
@Component
public class LadderMapper {

    // Convertit une partie en ligne d'historique, du point de vue du joueur courant 
    public HistoriquePartieDTO toHistoriqueDto(PartieEntity partie, String pseudoCourant) {
        if (partie == null) {
            return null;
        }
        JoueurEntity gagnant = partie.getGagnant();
        String pseudoGagnant = (gagnant == null) ? null : gagnant.getPseudo(); // pas de gagnant si la partie est en cours

        // Pseudos de tous les joueurs de la partie, triés pour avoir un ordre stable
        List<JoueurResponseDTO> joueurs = new ArrayList<>();
        if (partie.getJoueurs() != null) {
            for (JoueurEntity joueur : partie.getJoueurs()) {
                joueurs.add(new JoueurResponseDTO(joueur.getPseudo(), joueur instanceof MembreEntity, joueur.getId()));
            }
        }

        // Défis gagnés par le joueur courant : manches où il est le challenger et où le défi est gagné
        int nbDefisGagnes = 0;
        List<ResultatMancheDTO> manches = new ArrayList<>();
        if (partie.getMancheEntities() != null) {
            for (MancheEntity manche : partie.getMancheEntities()) {
                JoueurEntity challenger = manche.getJoueurEntity();
                if (Boolean.TRUE.equals(manche.getEstGagnee()) && challenger != null
                        && pseudoCourant.equals(challenger.getPseudo())) {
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
                ResultatMancheDTO mancheResultat = new ResultatMancheDTO(manche.getId(), i, manche.getJoueurEntity().getPseudo(),
                        enchere.getValeur(), manche.getEstGagnee(), manche.getEstGagnee() ? null : manche.getTuileEntity().getType().name());
                manches.add(mancheResultat);
            }
        }



        return new HistoriquePartieDTO(partie.getId(), partie.getDate(), partie.getNbJoueurs(), partie.getNbIA(),
                pseudoGagnant, joueurs, nbDefisGagnes, partie.getPointGagne(), partie.getMonnaieGagne(),manches);
    }

    // Convertit une ligne de données du tableau des scores en DTO
    public ScoreDTO toScoreDto(ScoreData score) {
        if (score == null) {
            return null;
        }
        return new ScoreDTO(score.getPseudo(), score.getPoints(), score.getNbVictoires());
    }
}