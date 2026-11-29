package fr.miage.skull.services.mock;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.RoundResult;
import fr.miage.skull.models.User;
import fr.miage.skull.services.HistoryService;

import java.util.ArrayList;
import java.util.List;

/** Fournit un historique fictif et transmet les signalements au service partagé. */
public class MockHistoryService implements HistoryService {
    private final fr.miage.skull.services.ReportService reports;
    public MockHistoryService(fr.miage.skull.services.ReportService reports) { this.reports = reports; }

    public List<GameHistory> recent(User user) {
        var result = new ArrayList<GameHistory>();
        for (int i = 5; i >= 1; i--) {
            boolean won = i % 2 == 1;
            String winner = won ? user.pseudo() : "Luna";
            var rounds = List.of(new RoundResult(user.pseudo(), 3, true, "—"), new RoundResult("Victor", 4, false, "Fleur"), new RoundResult(winner, 2, true, "—"));
            result.add(new GameHistory("Partie" + i, won ? 2 : 1, user.pseudo().equalsIgnoreCase("Victor")
                    ? List.of(user.pseudo(), "Luna", "alex")
                    : List.of(user.pseudo(), "Luna", "Victor"), winner, won, won ? 30 : 5, won ? 100 : 20, rounds));
        }
        return List.copyOf(result);
    }

    public void report(User reporter, String gameId, String player, String reason) {
        if (reason.isBlank()) throw new IllegalArgumentException("Motif obligatoire");
        // Le contrat historique contient la provenance, mais le service de signalement ne conserve que joueur et motif.
        reports.submit(player, reason);
    }
}
