package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class TuileDTO {
    @Schema(description="Identifiant de la tuile", example ="1", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer id;
    @Schema(description="Type de la tuile", example ="FLEUR", accessMode=Schema.AccessMode.READ_ONLY)
    private String type;
    @Schema(description="La tuile est face cachée", example ="false", accessMode=Schema.AccessMode.READ_ONLY)
    private Boolean estCachee;

    public TuileDTO(Integer id, String type, Boolean estCachee){
        this.id=id;
        this.type=type;
        this.estCachee=estCachee;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Boolean getEstCachee() {
        return estCachee;
    }

    public void setEstCachee(Boolean estCachee) {
        this.estCachee = estCachee;
    }
}
