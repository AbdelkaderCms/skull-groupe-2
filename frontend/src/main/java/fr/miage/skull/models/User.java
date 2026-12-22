package fr.miage.skull.models;

/**
 * Profil du joueur connecté, sans mot de passe ni jeton d’authentification.
 */
public record User(String courriel, String pseudo, int pieces, int points, boolean administrateur, Long id, Integer setEquipe) {
    public User(String courriel, String pseudo, int pieces, int points, boolean administrateur, Long id) {
        this(courriel, pseudo, pieces, points, administrateur, id, null);
    }

    // Les comptes simulés et les inscriptions sans session n’ont pas d’identifiant serveur.
    public User(String courriel, String pseudo, int pieces, int points, boolean administrateur) {
        this(courriel, pseudo, pieces, points, administrateur, null);
    }
}
