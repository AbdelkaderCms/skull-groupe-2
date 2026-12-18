package fr.miage.skull.services.mock;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.RoundResult;
import fr.miage.skull.models.User;
import fr.miage.skull.services.HistoryService;
import fr.miage.skull.services.ReportService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Fournit un historique fictif et partage les signalements avec l'administration mock. */
public class MockHistoryService implements HistoryService {
    private final ReportService signalements;

    public MockHistoryService(ReportService signalements) {
        this.signalements = signalements;
    }

    @Override
    public List<GameHistory> recentes(User utilisateur) {
        var resultat = new ArrayList<GameHistory>();
        String adversaire = utilisateur.pseudo().equalsIgnoreCase("Victor") ? "alex" : "Victor";
        for (int i = 5; i >= 1; i--) {
            boolean gagne = i % 2 == 1;
            String gagnant = gagne ? utilisateur.pseudo() : "Luna";
            var joueurs = List.of(
                    new GameHistory.Participant(null, utilisateur.pseudo(), true),
                    new GameHistory.Participant(null, "Luna", true),
                    new GameHistory.Participant(null, adversaire, true),
                    new GameHistory.Participant(null, "AliceIA", false)
            );
            var manches = List.of(
                    new RoundResult(utilisateur.pseudo(), 3, true, "—"),
                    new RoundResult(adversaire, 4, false, "Fleur"),
                    new RoundResult(gagnant, 2, true, "—")
            );
            resultat.add(new GameHistory("Partie" + i, LocalDateTime.now().minusDays(5 - i),
                    gagne ? 2 : 1, joueurs, gagnant, gagne, gagne ? 30 : 5, gagne ? 100 : 20, manches));
        }
        return List.copyOf(resultat);
    }

    @Override
    public void signaler(User auteur, GameHistory.Participant joueur, String motif) {
        if (!joueur.peutEtreSignalePar(auteur)) {
            throw new IllegalArgumentException("Ce joueur ne peut pas être signalé.");
        }
        if (motif == null || motif.isBlank()) throw new IllegalArgumentException("Motif obligatoire.");
        signalements.soumettre(joueur.pseudo(), motif);
    }
}
