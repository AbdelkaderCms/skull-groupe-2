package fr.miage.skull.services;

import fr.miage.skull.models.User;

import java.util.Optional;

/** Contrat d’authentification et d’inscription utilisé par les formulaires. */
public interface AuthService {
    Optional<User> login(String email, String password);

    Optional<User> register(String email, String pseudo, String password);
}
