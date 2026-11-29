package fr.miage.skull.models;

/** Une ligne du classement, avec un indicateur pour le joueur connecté. */
public record RankingEntry(String name, int points, int wins, boolean currentUser) {
}
