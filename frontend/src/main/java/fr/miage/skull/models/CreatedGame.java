package fr.miage.skull.models;

import java.util.Set;

/** État de la salle fourni par le serveur ou la simulation locale. */
public record CreatedGame(long id, Set<String> pseudoJoueurs, int nbJoueurs, int nbIA, Set<String> pseudosIA) {
}
