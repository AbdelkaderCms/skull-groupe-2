package fr.miage.skull.models;

/**
 * Résultat d’une manche : challenger, enchère, réussite et tuile perdue.
 */
public record RoundResult(String defieur, int enchere, boolean reussi, String tuilePerdue) {
}
