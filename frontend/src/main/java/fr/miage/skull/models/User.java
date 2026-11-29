package fr.miage.skull.models;

/** Profil du joueur connecté, sans mot de passe ni jeton d’authentification. */
public record User(String email, String pseudo, int coins, int points, boolean admin) {
}
