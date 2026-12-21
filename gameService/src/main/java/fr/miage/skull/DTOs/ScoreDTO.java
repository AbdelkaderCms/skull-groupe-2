package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

// Une ligne du tableau des scores : pseudo, points et victoires (jamais l'email ni le mot de passe)
public class ScoreDTO {
    @Schema(description = "Pseudo du membre", example = "jean123", accessMode = Schema.AccessMode.READ_ONLY)
    private String pseudo;
    @Schema(description = "Points du membre", example = "250", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer points;
    @Schema(description = "Nombre de parties gagnées par le membre", example = "12", accessMode = Schema.AccessMode.READ_ONLY)
    private Long nbVictoires;

    public ScoreDTO(String pseudo, Integer points, Long nbVictoires) {
        this.pseudo = pseudo;
        this.points = points;
        this.nbVictoires = nbVictoires;
    }

    public String getPseudo() { return pseudo; }
    public Integer getPoints() { return points; }
    public Long getNbVictoires() { return nbVictoires; }
}