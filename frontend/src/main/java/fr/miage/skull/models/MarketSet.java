package fr.miage.skull.models;

/**
 * État d’un set du catalogue pour le joueur courant.
 */
public record MarketSet(int id, int prix, boolean possede, boolean courant) {
}
