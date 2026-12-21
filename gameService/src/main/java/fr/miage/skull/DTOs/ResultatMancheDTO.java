package fr.miage.skull.DTOs;

public class ResultatMancheDTO {

    private Integer mancheId;
    private Integer numeroManche;
    private String pseudoChallenger;
    private Integer enchere;
    private Boolean estGagnee;
    private String typeTuilePerdue;

    public ResultatMancheDTO() {
    }

    public ResultatMancheDTO(Integer mancheId, Integer numeroManche,
                             String pseudoChallenger, Integer enchere,
                             Boolean estGagnee, String typeTuilePerdue) {
        this.mancheId = mancheId;
        this.numeroManche = numeroManche;
        this.pseudoChallenger = pseudoChallenger;
        this.enchere = enchere;
        this.estGagnee = estGagnee;
        this.typeTuilePerdue = typeTuilePerdue;
    }

    public Integer getMancheId() {
        return mancheId;
    }

    public void setMancheId(Integer mancheId) {
        this.mancheId = mancheId;
    }

    public Integer getNumeroManche() {
        return numeroManche;
    }

    public void setNumeroManche(Integer numeroManche) {
        this.numeroManche = numeroManche;
    }

    public String getPseudoChallenger() {
        return pseudoChallenger;
    }

    public void setPseudoChallenger(String pseudoChallenger) {
        this.pseudoChallenger = pseudoChallenger;
    }

    public Integer getEnchere() {
        return enchere;
    }

    public void setEnchere(Integer enchere) {
        this.enchere = enchere;
    }

    public Boolean getEstGagnee() {
        return estGagnee;
    }

    public void setEstGagnee(Boolean estGagnee) {
        this.estGagnee = estGagnee;
    }

    public String getTypeTuilePerdue() {
        return typeTuilePerdue;
    }

    public void setTypeTuilePerdue(String typeTuilePerdue) {
        this.typeTuilePerdue = typeTuilePerdue;
    }
}