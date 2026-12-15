package fr.miage.skull.services.mock;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.RoundResult;
import fr.miage.skull.models.User;
import fr.miage.skull.services.HistoryService;

import java.util.ArrayList;
import java.util.List;

/**
 * Fournit un historique fictif et transmet les signalements au service partagé.
 */
public class MockHistoryService implements HistoryService {
    private final fr.miage.skull.services.ReportService signalements;

    public MockHistoryService(fr.miage.skull.services.ReportService signalements) {
        this.signalements = signalements;
    }

    public List<GameHistory> recentes(User utilisateur) {
        var resultat = new ArrayList<GameHistory>();
        for (int i = 5; i >= 1; i--) {
            boolean gagne = i % 2 == 1;
            String gagnant = gagne ? utilisateur.pseudo() : "Luna";
            var manches = List.of(new RoundResult(utilisateur.pseudo(), 3, true, "—"), new RoundResult("Victor", 4, false, "Fleur"), new RoundResult(gagnant, 2, true, "—"));
            resultat.add(new GameHistory("Partie" + i, gagne ? 2 : 1, utilisateur.pseudo().equalsIgnoreCase("Victor")
                    ? List.of(utilisateur.pseudo(), "Luna", "alex")
                    : List.of(utilisateur.pseudo(), "Luna", "Victor"), gagnant, gagne, gagne ? 30 : 5, gagne ? 100 : 20, manches));
        }
        return List.copyOf(resultat);
    }

    public void signaler(User auteur, String idPartie, String joueur, String motif) {
        if (motif.isBlank()) throw new IllegalArgumentException("Motif obligatoire");
        // Le contrat historique contient la provenance, mais le service de signalement ne conserve que joueur et motif.
        signalements.soumettre(joueur, motif);
    }
}
