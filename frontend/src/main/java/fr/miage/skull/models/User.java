package fr.miage.skull.models;

/**
 * Profil du joueur connecté, sans mot de passe ni jeton d’authentification.
 */
public record User(String courriel, String pseudo, int pieces, int points, boolean administrateur) {
}
