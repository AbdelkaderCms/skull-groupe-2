package fr.miage.skull.services;

/**
 * Signale un bannissement après validation des identifiants.
 */
public class AccountBannedException extends RuntimeException {
    public AccountBannedException() {
        super("Compte banni");
    }
}
