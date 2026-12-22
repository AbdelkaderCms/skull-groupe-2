package fr.miage.skull.services.api;

import fr.miage.skull.models.RankingEntry;
import fr.miage.skull.models.User;
import fr.miage.skull.services.PlayerService;

import java.util.Comparator;
import java.util.List;

/**
 * Récupère le classement réel auprès du backend.
 */
public final class ApiPlayerService implements PlayerService {
    private final ApiClient client;

    public ApiPlayerService(ApiClient client) {
        this.client = client;
    }

    private record ScoreDTO(String pseudo, int points, long nbVictoires) {
    }

    private record ScoresResponseDTO(List<ScoreDTO> scores) {
    }

    @Override
    public List<RankingEntry> classement(User utilisateur) throws Exception {
        String reponse = client.requete("/api/membres/scores", null, 200);
        var classement = client.json.readValue(reponse, ScoresResponseDTO.class);
        return classement.scores().stream()
                .sorted(Comparator.comparingInt(ScoreDTO::points).reversed())
                .map(score -> new RankingEntry(score.pseudo(), score.points(), score.nbVictoires(),
                        score.pseudo().equals(utilisateur.pseudo())))
                .toList();
    }
}
