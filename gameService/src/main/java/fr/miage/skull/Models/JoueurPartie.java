package fr.miage.skull.Models;

import jakarta.persistence.Embeddable;

@Embeddable
public class JoueurPartie {
    private String pseudo;
    private String setId;

    public JoueurPartie(String pseudo, String setId) {
        this.pseudo = pseudo;
        this.setId = setId;
    }

    public JoueurPartie() {

    }

    public void setPseudo(String pseudo) {
        this.pseudo = pseudo;
    }

    public void setSetId(String setId) {
        this.setId = setId;
    }

    public String getPseudo() {
        return pseudo;
    }

    public String getSetId() {
        return setId;
    }
}
