package fr.miage.skull.services;

import fr.miage.skull.models.GameState;
import fr.miage.skull.models.Tile;

/**
 * Contrat local du jeu ; une future implémentation API devra faire autorité sur les actions.
 */
public interface GamePlayService {
    // Instantané destiné à l’affichage.
    GameState etat();

    void poser(Tile tuile);

    void enchere(int valeur);

    void passer();

    void retourner(String proprietaire);

    // Acquitte le résultat de manche avant de poursuivre.
    void continuer();

    // Action réservée à la simulation locale.
    void simulerAdversaire();
}
