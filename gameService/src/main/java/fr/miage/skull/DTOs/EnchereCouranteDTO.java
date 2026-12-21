package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class EnchereCouranteDTO {
    @Schema(description="Enchère en cours (null si aucune enchère)", accessMode=Schema.AccessMode.READ_ONLY)
    private EnchereDTO enchereCourante;
    @Schema(description="Enchère minimale possible", example ="3", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer enchereMinimale;

    public EnchereCouranteDTO(EnchereDTO enchereCourante, Integer enchereMinimale){
        this.enchereCourante=enchereCourante;
        this.enchereMinimale=enchereMinimale;
    }

    public EnchereDTO getEnchereCourante() {
        return enchereCourante;
    }

    public void setEnchereCourante(EnchereDTO enchereCourante) {
        this.enchereCourante = enchereCourante;
    }

    public Integer getEnchereMinimale() {
        return enchereMinimale;
    }

    public void setEnchereMinimale(Integer enchereMinimale) {
        this.enchereMinimale = enchereMinimale;
    }
}
