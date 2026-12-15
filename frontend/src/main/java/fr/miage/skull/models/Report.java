package fr.miage.skull.models;

/**
 * Signalement en attente ; l’identifiant technique distingue les demandes.
 */
public record Report(long id, String joueur, String motif) {
}
