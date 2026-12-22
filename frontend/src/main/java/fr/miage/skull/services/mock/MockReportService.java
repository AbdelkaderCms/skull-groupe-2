package fr.miage.skull.services.mock;

import fr.miage.skull.models.Report;
import fr.miage.skull.services.ReportService;

import java.util.*;

/** Conserve les signalements et bannissements en mémoire pour les tests locaux. */
public class MockReportService implements ReportService {
    private final Map<Long, Report> signalements = new LinkedHashMap<>();
    private final Set<String> bannis = new HashSet<>();
    private long prochainId;

    public void soumettre(String joueur, String motif) {
        if (joueur.isBlank() || motif.isBlank()) throw new IllegalArgumentException("Motif et joueur obligatoires");
        long id = ++prochainId;
        // En mock, seul l'identifiant du signalement est nécessaire pour retrouver le joueur.
        signalements.put(id, new Report(id, null, joueur, motif.trim()));
    }

    @Override
    public List<Report> enAttente() {
        return List.copyOf(signalements.values());
    }

    @Override
    public boolean peutRejeter(Report signalement) {
        return signalements.containsKey(signalement.id());
    }

    @Override
    public boolean peutBannir(Report signalement) {
        return signalements.containsKey(signalement.id());
    }

    @Override
    public void rejeter(Report signalement) {
        if (!peutRejeter(signalement)) throw new IllegalStateException("Signalement introuvable.");
        signalements.remove(signalement.id());
    }

    @Override
    public void bannir(Report signalement) {
        Report demande = signalements.get(signalement.id());
        if (demande == null) throw new IllegalStateException("Signalement introuvable.");
        // Le pseudo normalisé permet de retrouver le ban lors de la connexion.
        bannis.add(demande.joueur().toLowerCase(Locale.ROOT));
        // Comme sur le serveur, tous les signalements de ce joueur sont traités par le ban.
        signalements.values().removeIf(autre -> autre.joueur().equalsIgnoreCase(demande.joueur()));
    }

    public boolean estBanni(String joueur) {
        return bannis.contains(joueur.toLowerCase(Locale.ROOT));
    }
}
