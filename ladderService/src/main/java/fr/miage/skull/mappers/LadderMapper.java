package fr.miage.skull.mappers;

import fr.miage.skull.DTOs.ScoreDTO;
import fr.miage.skull.Models.ScoreData;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Mapper du Ladder : convertit les entités et les données en DTO
@Component
public class LadderMapper {

    // Convertit une ligne de données du tableau des scores en DTO
    public ScoreDTO toScoreDto(ScoreData score) {
        if (score == null) {
            return null;
        }
        return new ScoreDTO(score.getPseudo(), score.getPoints(), score.getNbVictoires());
    }
}