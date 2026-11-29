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
    private record Account(User user, String password) {}

    private final Map<String, Account> accounts = new HashMap<>();
    private final Set<String> reservedPseudos = Set.of("luna", "victor", "nora", "hugo", "aliceia", "bobia", "charlyia", "davidia", "emmaia");

    private final ReportService reports;

    public MockAuthService(ReportService reports) {
        this.reports = reports;
        accounts.put("alex@skull.test", new Account(new User("alex@skull.test", "alex", 1240, 220, false), "test"));
        accounts.put("victor@skull.test", new Account(new User("victor@skull.test", "Victor", 1240, 0, false), "test"));
        accounts.put("admin@skull.test", new Account(new User("admin@skull.test", "admin", 1240, 220, true), "test"));
    }

    @Override
    public Optional<User> login(String email, String password) {
        Account account = accounts.get(normalize(email));
        if (account == null || !account.password().equals(password)) {
            return Optional.empty();
        }
        // Vérifie le ban seulement après les bons identifiants.
        if (reports.isBanned(account.user().pseudo())) {
            throw new AccountBannedException();
        }
        return Optional.of(account.user());
    }

    @Override
    public Optional<User> register(String email, String pseudo, String password) {
        String address = normalize(email);
        // Conserve la casse du pseudo affiché, mais compare les pseudos sans tenir compte de la casse.
        String chosen = pseudo.trim();
        if (!address.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || chosen.isBlank()
                || password.isBlank() || password.length() < 6 || accounts.containsKey(address)
                || reservedPseudos.contains(normalize(chosen))
                || accounts.values().stream().anyMatch(a -> normalize(a.user().pseudo()).equals(normalize(chosen)))) {
            return Optional.empty();
        }
        User user = new User(address, chosen, 1240, 0, false);
        accounts.put(address, new Account(user, password));
        return Optional.of(user);
    }

    // Normalisation indépendante de la langue du système.
    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
