package fr.miage.skull.services;

import fr.miage.skull.models.CreatedGame;

/** Contrat de création de partie, indépendant du mode mock ou API. */
public interface GameService {
    CreatedGame create(String pseudo, int nbJoueurs, int nbIA) throws Exception;
}
