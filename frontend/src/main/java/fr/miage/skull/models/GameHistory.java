package fr.miage.skull.models;

import java.util.List;

/**
 * Résumé d’une partie passée et liste de ses manches.
 */
public record GameHistory(String id, int defis, List<String> joueurs, String gagnant, boolean gagne, int points,
                          int pieces, List<RoundResult> manches) {
}
