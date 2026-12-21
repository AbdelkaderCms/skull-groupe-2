package skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class EnchereDTO {
    @Schema(description="Identifiant du joueur qui a fait l'enchère", example ="3", accessMode=Schema.AccessMode.READ_ONLY)
    private Long joueurId;
    @Schema(description="Valeur de l'enchère", example ="2", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer valeur;

    public EnchereDTO(Long joueurId, Integer valeur){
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
