package fr.miage.skull.services.mock;

import fr.miage.skull.models.Report;
import fr.miage.skull.services.ReportService;

import java.util.*;

/**
 * Conserve les signalements et bannissements en mémoire pour les tests locaux.
 */
public class MockReportService implements ReportService {
    // LinkedHashMap conserve l’ordre de dépôt des demandes.
    private final Map<Long, Report> signalements = new LinkedHashMap<>();
    private final Set<String> bannis = new HashSet<>();
    private long prochainId;

    public void soumettre(String joueur, String motif) {
        if (joueur.isBlank() || motif.isBlank()) throw new IllegalArgumentException("Motif et joueur obligatoires");
        long id = ++prochainId;
        signalements.put(id, new Report(id, joueur, motif.trim()));
    }

    public List<Report> enAttente() {
        return List.copyOf(signalements.values());
    }

    public void rejeter(long id) {
        signalements.remove(id);
    }

    public void bannir(long id) {
        Report signalement = signalements.get(id);
        if (signalement == null) return;
        // Le pseudo normalisé permet de retrouver le ban lors de la connexion.
        bannis.add(signalement.joueur().toLowerCase(Locale.ROOT));
        signalements.remove(id);
    }

    public boolean estBanni(String joueur) {
        return bannis.contains(joueur.toLowerCase(Locale.ROOT));
    }
}
