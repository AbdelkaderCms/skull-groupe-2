package fr.miage.skull.DTOs;

public class UpdateScoreDTO {

    private Integer score;
    private Integer monnaie;

    public UpdateScoreDTO() {
    }

    public UpdateScoreDTO(Integer score, Integer monnaie) {
        this.score = score;
        this.monnaie = monnaie;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public Integer getMonnaie() {
        return monnaie;
    }

    public void setMonnaie(Integer monnaie) {
        this.monnaie = monnaie;
    }
}
