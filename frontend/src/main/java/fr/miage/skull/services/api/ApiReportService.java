package fr.miage.skull.services.api;

import fr.miage.skull.models.Report;
import fr.miage.skull.services.ReportService;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Consulte les signalements réels et transmet les décisions autorisées au serveur. */
public final class ApiReportService implements ReportService {
    private final ApiClient client;

    private record SignalementDTO(Integer id, Long idMembre, String pseudo, String message) {}

    public ApiReportService(ApiClient client) {
        this.client = client;
    }

    @Override
    public List<Report> enAttente() throws Exception {
        String reponse = client.requete("/api/signalements", null, 200);
        var signalements = client.json.readValue(reponse, SignalementDTO[].class);
        if (signalements == null) throw new IllegalStateException("Liste de signalements absente.");
        return Arrays.stream(signalements).map(this::convertir).toList();
    }

    private Report convertir(SignalementDTO signalement) {
        if (signalement == null || signalement.id() == null || signalement.id() <= 0
                || signalement.idMembre() == null || signalement.idMembre() <= 0
                || signalement.message() == null || signalement.message().isBlank()) {
            throw new IllegalStateException("Signalement incomplet dans la réponse du serveur.");
        }
        // Le pseudo sert à l’affichage ; les décisions utilisent les identifiants.
        return new Report(signalement.id().longValue(), signalement.idMembre(), signalement.pseudo(), signalement.message());
    }

    @Override
    public boolean peutBannir(Report signalement) {
        return signalement.idMembre() != null && signalement.idMembre() > 0;
    }

    @Override
    public boolean peutRejeter(Report signalement) {
        return signalement.id() != null && signalement.id() > 0;
    }

    @Override
    public void bannir(Report signalement) throws Exception {
        if (!peutBannir(signalement)) {
            throw new IllegalStateException("Identifiant du membre signalé absent.");
        }
        String corps = client.json.writeValueAsString(Map.of("estBanni", true));
        client.requete("PATCH", "/api/membres/" + signalement.idMembre() + "/banni", corps, 204);
    }

    @Override
    public void rejeter(Report signalement) throws Exception {
        if (!peutRejeter(signalement)) {
            throw new IllegalStateException("Identifiant du signalement absent.");
        }
        client.requete("DELETE", "/api/signalements/" + signalement.id(), null, 204);
    }
}
