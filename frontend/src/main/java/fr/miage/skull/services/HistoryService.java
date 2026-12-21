package fr.miage.skull.services;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.User;

import java.util.List;

/** Consultation de l'historique et signalement d'un participant humain. */
public interface HistoryService {
    List<GameHistory> recentes(User utilisateur) throws Exception;

    void signaler(User auteur, GameHistory.Participant joueur, String motif) throws Exception;
}
