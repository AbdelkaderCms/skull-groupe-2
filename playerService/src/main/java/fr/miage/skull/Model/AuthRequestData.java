package fr.miage.skull.Model;

public class AuthRequestData {
    String pseudo;
    String mdp;

    public AuthRequestData(String pseudo, String mdp) {
        this.pseudo = pseudo;
        this.mdp = mdp;
    }

    public String getPseudo() {
        return pseudo;
    }

    public String getMdp() {
        return mdp;
    }
}
