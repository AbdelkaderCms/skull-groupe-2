package fr.miage.skull.DTOs;

public class MembreDetailResponseDTO {

    private Long id;
    private String pseudo;
    private Integer points;
    private Integer monnaie;
    private Boolean estBanni;

    public MembreDetailResponseDTO(Long id, String pseudo, Integer points, Integer monnaie, Boolean estBanni) {
        this.id = id;
        this.pseudo = pseudo;
        this.points = points;
        this.monnaie = monnaie;
        this.estBanni = estBanni;
    }

    public Long getId() {
        return id;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Integer getPoints() {
        return points;
    }

    public Integer getMonnaie() {
        return monnaie;
    }

    public Boolean getEstBanni() {
        return estBanni;
    }

}