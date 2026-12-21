package fr.miage.skull.DTOs;

import java.util.List;
import java.util.Set;

public class MembreDetailResponseDTO {

    private Long id;
    private String pseudo;
    private Integer points;
    private Integer monnaie;
    private Boolean estBanni;
    private Integer set;
    private Set<Integer> setsPossedes;

    public MembreDetailResponseDTO(Long id, String pseudo, Integer points, Integer monnaie, Boolean estBanni, Integer set, Set<Integer> setPossedes) {
        this.id = id;
        this.pseudo = pseudo;
        this.points = points;
        this.monnaie = monnaie;
        this.estBanni = estBanni;
        this.set = set;
        this.setsPossedes = setPossedes;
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

    public Integer getSet() {
        return set;
    }

    public Set<Integer> getSetsPossedes() {
        return setsPossedes;
    }
}