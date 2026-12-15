package fr.miage.skull.services.api;

import fr.miage.skull.models.User;
import fr.miage.skull.services.AuthService;

import java.util.Base64;
import java.util.Map;
import java.util.Optional;

/**
 * Authentification REST ; le serveur reste responsable de la validation du JWT.
 */
public final class ApiAuthService implements AuthService {
    private final ApiClient client;

    public ApiAuthService(ApiClient client) {
        this.client = client;
    }

    @Override
    public Optional<User> connecter(String pseudo, String motDePasse) {
        client.autorisation(null);
        try {
            String corps = client.json.writeValueAsString(Map.of("pseudo", pseudo, "mdp", motDePasse));
            String autorisation = client.requete("/api/login", corps, 200).trim();

            if (!autorisation.startsWith("Bearer ")) throw new IllegalStateException("Format de jeton inattendu.");

            String[] segments = autorisation.substring(7).split("\\.", -1);

            if (segments.length != 3) throw new IllegalStateException("Jeton invalide.");

            // Lecture locale pour l'affichage uniquement, sans validation cryptographique côté client.
            var donnees = client.json.readTree(Base64.getUrlDecoder().decode(segments[1]));
            String nom = donnees.path("sub").asText("");
            if (nom.isBlank() || !donnees.path("roles").isArray())
                throw new IllegalStateException("Identité absente du jeton.");
            boolean admin = false;
            for (var role : donnees.path("roles")) {
                if ("ROLE_ADMIN".equals(role.asText())) admin = true;
            }
            // Profil incomplet pour le moment.
            User utilisateur = new User("", nom, 0, 0, admin);
            client.autorisation(autorisation);
            return Optional.of(utilisateur);
        } catch (ApiClient.ErreurHttp erreur) {
            if (erreur.statut == 401) return Optional.empty();
            throw erreur;
        } catch (Exception erreur) {
            throw new IllegalStateException("Connexion au serveur impossible ou réponse invalide.", erreur);
        }
    }

    @Override
    public Optional<User> inscrire(String courriel, String pseudo, String motDePasse) {
        try {
            String corps = client.json.writeValueAsString(Map.of("mail", courriel, "pseudo", pseudo, "mdp", motDePasse));
            client.requete("/api/membres", corps, 201);
            // L'inscription ne fournit pas de token : le formulaire renvoie vers la connexion.
            return Optional.of(new User(courriel, pseudo, 0, 0, false));
        } catch (ApiClient.ErreurHttp erreur) {
            if (erreur.statut == 409) return Optional.empty();
            throw erreur;
        } catch (Exception erreur) {
            throw new IllegalStateException("Inscription non confirmée. Vérifiez avant de réessayer.", erreur);
        }
    }
}
