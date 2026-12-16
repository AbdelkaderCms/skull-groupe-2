package fr.miage.skull.services;

import fr.miage.skull.models.AvailableGame;
import fr.miage.skull.models.CreatedGame;

import java.util.List;

/**
 * Contrat de création de partie, indépendant du mode mock ou API.
 */
public interface GameService {
    // Ces opérations restent indisponibles en API tant que le contrat serveur est inconnu.
    default List<AvailableGame> disponibles() throws Exception {
        throw new UnsupportedOperationException("Recherche non disponible en mode API.");
    }

    default CreatedGame rejoindre(long id, String pseudo) throws Exception {
        throw new UnsupportedOperationException("Connexion à une partie non disponible en mode API.");
    }

    default void quitter(long id, String pseudo) throws Exception {
        throw new UnsupportedOperationException("Départ non disponible en mode API.");
    }

    CreatedGame creer(String pseudo, int nbJoueurs, int nbIA) throws Exception;
}
