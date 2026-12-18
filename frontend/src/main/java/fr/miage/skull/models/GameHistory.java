package fr.miage.skull.models;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Résumé d'une partie et, lorsqu'elles sont disponibles, ses récompenses et ses manches.
 * Une valeur null indique une information que le serveur n'a pas fournie.
 */
public record GameHistory(String id, LocalDateTime date, int defis, List<Participant> joueurs,
                          String gagnant, boolean gagne, Integer points, Integer pieces,
                          List<RoundResult> manches) {


    public record Participant(Long id, String pseudo, boolean membre) {
        public boolean peutEtreSignalePar(User auteur) {
            return auteur != null && membre && !pseudo.equalsIgnoreCase(auteur.pseudo());
        }
    }

    public boolean resultatConnu() {
        return gagnant != null && !gagnant.isBlank();
    }

    public boolean detailsDisponibles() {
        return manches != null;
    }
}
