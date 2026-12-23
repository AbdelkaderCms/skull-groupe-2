package fr.miage.skull.models;

import java.util.List;

/**
 * Vue publique du jeu : seules les tuiles personnelles et retournées sont révélées.
 */
public record GameState(long id, int manche, GamePhase phase, String tour, String encherisseur,
                        int enchere, List<Player> joueurs, List<Tile> main, List<TuileRetournee> tuilesRetournees,
                        List<String> pilesRetournables, String message, String gagnant, Tile tuilePerdue) {
    // Informations publiques d’un participant ; stacked compte les tuiles encore cachées.
    public record Player(String pseudo, int tuilesRestantes, int defisReussis, int tuilesPosees, boolean retire) {
    }

    // Seules nos propres tuiles retournées utilisent les sprites du set équipé.
    public record TuileRetournee(Tile tuile, boolean personnelle) {
    }

    public int totalTuilesPosees() {
        return joueurs.stream().mapToInt(Player::tuilesPosees).sum();
    }
}
