package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class EnchereDTO {
    @Schema(description="Identifiant du joueur qui a fait l'enchère", example ="3", accessMode=Schema.AccessMode.READ_ONLY)
    private String joueur;
    @Schema(description="Valeur de l'enchère", example ="2", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer valeur;

    public EnchereDTO(String joueur, Integer valeur){
        this.joueur=joueur;
        this.valeur=valeur;
    }

    public String getJoueur() {
        return joueur;
    }

    public void setJoueur(String joueur) {
        this.joueur = joueur;
    }

    public Integer getValeur() {
        return valeur;
    }

    public void setValeur(Integer valeur) {
        this.valeur = valeur;
    }
}
