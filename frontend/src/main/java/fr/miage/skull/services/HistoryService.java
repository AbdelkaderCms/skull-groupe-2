package fr.miage.skull.services;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.User;

import java.util.List;

/** Contrat de consultation de l’historique et d’envoi de signalements. */
public interface HistoryService {
    List<GameHistory> recent(User user);

    void report(User reporter, String gameId, String player, String reason);
}
