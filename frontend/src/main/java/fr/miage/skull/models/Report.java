package fr.miage.skull.models;


/** Signalement en attente : pseudo pour l'affichage, identifiants pour les décisions côté serveur. */

public record Report(Long id, Long idMembre, String joueur, String motif) {

    public String designation() {
        return joueur != null && !joueur.isBlank() ? joueur : "Membre n° " + idMembre;
    }
}
