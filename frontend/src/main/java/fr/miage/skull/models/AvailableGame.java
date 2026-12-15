package fr.miage.skull.models;

/**
 * Informations nécessaires à la recherche, sans dépendance au futur DTO du serveur.
 */
public record AvailableGame(long id, String hote, int rejoints, int capacite, int ia) {
}
