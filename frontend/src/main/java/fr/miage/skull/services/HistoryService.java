package fr.miage.skull.services;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.User;

import java.util.List;

/**
 * Contrat de consultation de l’historique et d’envoi de signalements.
 */
public interface HistoryService {
    List<GameHistory> recentes(User utilisateur);

    void signaler(User auteur, String idPartie, String joueur, String motif);
}
