package fr.miage.skull.Models;

// Données d'une ligne du tableau des scores : pseudo, points et nombre de victoires
public class ScoreData {
    private final String pseudo;
    private final Integer points;
    private final long nbVictoires;

    public ScoreData(String pseudo, Integer points, long nbVictoires) {
        this.pseudo = pseudo;
        this.points = points;
        this.nbVictoires = nbVictoires;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Integer getPoints() {
        return points;
    }

    public long getNbVictoires() {
        return nbVictoires;
    }
}