package fr.miage.skull.models;

import java.util.Set;

/**
 * État de la salle fourni par le serveur ou la simulation locale.
 * Le pseudo de l’hôte est résolu indépendamment de l’ordre des participants.
 */
public record CreatedGame(long id, Set<String> pseudoJoueurs, int nbJoueurs, int nbIA, String hote, Set<String> pseudosIA) {
}
