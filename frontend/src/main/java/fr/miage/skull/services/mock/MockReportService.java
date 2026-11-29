package fr.miage.skull.services.mock;

import fr.miage.skull.models.Report;
import fr.miage.skull.services.ReportService;
import java.util.*;

/** Conserve les signalements et bannissements en mémoire pour les tests locaux. */
public class MockReportService implements ReportService {
    // LinkedHashMap conserve l’ordre de dépôt des demandes.
    private final Map<Long, Report> reports = new LinkedHashMap<>();
    private final Set<String> banned = new HashSet<>();
    private long nextId;
    public void submit(String player, String reason) {
        if (player.isBlank() || reason.isBlank()) throw new IllegalArgumentException("Motif et joueur obligatoires");
        long id = ++nextId;
        reports.put(id, new Report(id, player, reason.trim()));
    }
    public List<Report> pending() {
        return List.copyOf(reports.values());
    }
    public void reject(long id) {
        reports.remove(id);
    }
    public void ban(long id) {
        Report report = reports.get(id);
        if (report == null) return;
        // Le pseudo normalisé permet de retrouver le ban lors de la connexion.
        banned.add(report.player().toLowerCase(Locale.ROOT));
        reports.remove(id);
    }
    public boolean isBanned(String player) {
        return banned.contains(player.toLowerCase(Locale.ROOT));
    }
}
