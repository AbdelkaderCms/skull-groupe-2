package fr.miage.skull.models;

/**
 * Une ligne du classement, avec un indicateur pour le joueur connecté.
 */
public record RankingEntry(String nom, int points, long victoires, boolean utilisateurCourant) {
}
