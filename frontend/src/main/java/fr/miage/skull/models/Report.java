package fr.miage.skull.models;

/** Signalement en attente : le pseudo est fourni en mock, l'identifiant du membre en API. */
public record Report(Long id, Long idMembre, String joueur, String motif) {

    public String designation() {
        return joueur != null && !joueur.isBlank() ? joueur : "Membre n° " + idMembre;
    }
}
