package skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description="Représentation d'une enchère")
public class CreerEnchereDTO {
    @Schema(description="Identifiant du joueur qui enchérit", example ="3")
    private Long joueurId;
    @Schema(description="Nombre de fleurs que le joueur pense pouvoir retourner", example ="3")
    private Integer valeur;

    public CreerEnchereDTO(){}
    public CreerEnchereDTO(Long joueurId, Integer valeur){
        this.joueurId=joueurId;
        this.valeur=valeur;
    }

    public Long getJoueurId() {
        return joueurId;
    }

    public void setJoueurId(Long joueurId) {
        this.joueurId = joueurId;
    }

    public Integer getValeur() {
        return valeur;
    }

    public void setValeur(Integer valeur) {
        this.valeur = valeur;
    }
}
