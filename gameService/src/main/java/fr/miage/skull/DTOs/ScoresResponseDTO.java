package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// Réponse de GET /membres/scores : le contrat API attend un objet {"scores": [...]}
public class ScoresResponseDTO {
    @Schema(description = "Classement des membres, du plus de points au moins de points", accessMode = Schema.AccessMode.READ_ONLY)
    private List<ScoreDTO> scores;

    public ScoresResponseDTO(List<ScoreDTO> scores) {
        this.scores = scores;
    }

    public List<ScoreDTO> getScores() {
        return scores;
    }
}