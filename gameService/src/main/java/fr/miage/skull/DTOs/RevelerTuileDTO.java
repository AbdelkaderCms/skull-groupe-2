package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description="Challenger qui révèle une tuile")
public class RevelerTuileDTO {
    @Schema(description="Identifiant du challenger", example ="3")
    private Long joueurId;

    public RevelerTuileDTO(){}
    public RevelerTuileDTO(Long joueurId){
        this.joueurId=joueurId;
    }

    public Long getJoueurId() {
        return joueurId;
    }

    public void setJoueurId(Long joueurId) {
        this.joueurId = joueurId;
    }
}
