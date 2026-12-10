package fr.miage.skull.services.mock;

import fr.miage.skull.models.User;
import fr.miage.skull.services.AuthService;
import fr.miage.skull.services.ReportService;
import fr.miage.skull.services.AccountBannedException;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Simulation locale uniquement : comptes en mémoire, jamais de vrais mots de passe.
/** Gère les comptes de démonstration en mémoire, sans authentification réelle. */
public class MockAuthService implements AuthService {
    private record Account(User utilisateur, String motDePasse) {}

    private final Map<String, Account> comptes = new HashMap<>();
    private final Set<String> pseudosReserves = Set.of("luna", "victor", "nora", "hugo", "aliceia", "bobia", "charlyia", "davidia", "emmaia");

    private final ReportService signalements;

    public MockAuthService(ReportService signalements) {
        this.signalements = signalements;
        comptes.put("alex@skull.test", new Account(new User("alex@skull.test", "alex", 1240, 220, false), "test"));
        comptes.put("victor@skull.test", new Account(new User("victor@skull.test", "Victor", 1240, 0, false), "test"));
        comptes.put("admin@skull.test", new Account(new User("admin@skull.test", "admin", 1240, 220, true), "test"));
    }

    @Override
    public Optional<User> connecter(String courriel, String motDePasse) {
        Account compte = comptes.get(normaliser(courriel));
        if (compte == null || !compte.motDePasse().equals(motDePasse)) {
            return Optional.empty();
        }
        // Vérifie le ban seulement après les bons identifiants.
        if (signalements.estBanni(compte.utilisateur().pseudo())) {
            throw new AccountBannedException();
        }
        return Optional.of(compte.utilisateur());
    }

    @Override
    public Optional<User> inscrire(String courriel, String pseudo, String motDePasse) {
        String adresse = normaliser(courriel);
        // Conserve la casse du pseudo affiché, mais compare les pseudos sans tenir compte de la casse.
        String choisi = pseudo.trim();
        if (!adresse.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || choisi.isBlank()
                || motDePasse.isBlank() || motDePasse.length() < 6 || comptes.containsKey(adresse)
                || pseudosReserves.contains(normaliser(choisi))
                || comptes.values().stream().anyMatch(ancienneValeur -> normaliser(ancienneValeur.utilisateur().pseudo()).equals(normaliser(choisi)))) {
            return Optional.empty();
        }
        User utilisateur = new User(adresse, choisi, 1240, 0, false);
        comptes.put(adresse, new Account(utilisateur, motDePasse));
        return Optional.of(utilisateur);
    }

    // Normalisation indépendante de la langue du système.
    private static String normaliser(String valeur) {
        return valeur.trim().toLowerCase(Locale.ROOT);
    }
}
