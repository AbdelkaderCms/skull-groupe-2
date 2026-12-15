package fr.miage.skull.models;

import java.util.Set;

/**
 * Réponse de création de partie : identifiant, participants connus et capacité prévue.
 */
public record CreatedGame(long id, Set<String> pseudoJoueurs, int nbJoueurs, int nbIA) {
}
