package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class DefiDTO {
    @Schema(description="Nombre de fleurs à révéler", example ="3", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer objectif;
    @Schema(description="Nombre de fleurs déjà révélées", example ="1", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer fleursRevelees;
    @Schema(description="Statut du défi", example ="EN_COURS", accessMode=Schema.AccessMode.READ_ONLY)
    private String statut;

    public DefiDTO(Integer objectif, Integer fleursRevelees, String statut){
        this.objectif=objectif;
        this.fleursRevelees=fleursRevelees;
        this.statut=statut;
    }

    public Integer getObjectif() {
        return objectif;
    }

    public void setObjectif(Integer objectif) {
        this.objectif = objectif;
    }

    public Integer getFleursRevelees() {
        return fleursRevelees;
    }

    public void setFleursRevelees(Integer fleursRevelees) {
        this.fleursRevelees = fleursRevelees;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
