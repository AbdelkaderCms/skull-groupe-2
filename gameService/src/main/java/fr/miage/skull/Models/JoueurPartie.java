package fr.miage.skull.Models;

import jakarta.persistence.Embeddable;

@Embeddable
public class JoueurPartie {
    private String pseudo;
    private Integer setId;

    public JoueurPartie(String pseudo, Integer setId) {
        this.pseudo = pseudo;
        this.setId = setId;
    }

    public JoueurPartie() {

    }

    public void setPseudo(String pseudo) {
        this.pseudo = pseudo;
    }

    public void setSetId(Integer setId) {
        this.setId = setId;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Integer getSetId() {
        return setId;
    }
}
