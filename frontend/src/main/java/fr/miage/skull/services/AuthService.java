package fr.miage.skull.services;

import fr.miage.skull.models.User;

import java.util.Optional;

/**
 * Contrat d’authentification et d’inscription utilisé par les formulaires.
 */
public interface AuthService {
    Optional<User> connecter(String courriel, String motDePasse);

    Optional<User> inscrire(String courriel, String pseudo, String motDePasse);
}
