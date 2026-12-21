package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description="Représentation d'une enchère")
public class CreerEnchereDTO {
    @Schema(description="Identifiant du joueur qui enchérit", example ="3")
    private String joueur;
    @Schema(description="Nombre de fleurs que le joueur pense pouvoir retourner", example ="3")
    private Integer valeur;

    public CreerEnchereDTO(){}
    public CreerEnchereDTO(String joueurId, Integer valeur){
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
