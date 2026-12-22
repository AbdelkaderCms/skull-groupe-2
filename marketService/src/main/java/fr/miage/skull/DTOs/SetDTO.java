package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class SetDTO {
    @Schema(description="Identifiant du set", example ="2", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer id;

    public SetDTO(Integer id){
        this.id=id;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }
}
