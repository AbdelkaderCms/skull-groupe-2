package fr.miage.skull.DTOs;

public class AjoutSetDTO {

    private Integer prix;
    private Integer setId;

    public AjoutSetDTO() {
    }

    public AjoutSetDTO(Integer prix, Integer setId) {
        this.prix = prix;
        this.setId = setId;
    }

    public Integer getPrix() {
        return prix;
    }

    public void setPrix(Integer prix) {
        this.prix = prix;
    }

    public Integer getSetId() {
        return setId;
    }

    public void setSetId(Integer setId) {
        this.setId = setId;
    }
}
