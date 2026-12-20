package fr.miage.skull.models;

public record Report(Long id, Long idMembre, String joueur, String motif) {

    public String designation() {
        return joueur != null && !joueur.isBlank() ? joueur : "Membre n° " + idMembre;
    }
}
