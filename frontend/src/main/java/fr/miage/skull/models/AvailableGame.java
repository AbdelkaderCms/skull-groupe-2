package fr.miage.skull.models;

import java.util.Set;

/** Informations affichées dans la recherche de parties. */
public record AvailableGame(long id, Set<String> pseudosJoueurs, int rejoints, int capacite, int ia) {
}
