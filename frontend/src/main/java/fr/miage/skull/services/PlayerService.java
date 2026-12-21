package fr.miage.skull.services;

import fr.miage.skull.models.RankingEntry;
import fr.miage.skull.models.User;

import java.util.List;

/**
 * Contrat de consultation du classement.
 */
public interface PlayerService {
    List<RankingEntry> classement(User utilisateur) throws Exception;
}
