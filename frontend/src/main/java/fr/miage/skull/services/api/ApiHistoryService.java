package fr.miage.skull.services.api;

import com.fasterxml.jackson.databind.JsonNode;
import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.User;
import fr.miage.skull.services.HistoryService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Fournit l'historique réel et transmet les signalements au serveur. */
public final class ApiHistoryService implements HistoryService {
    private static final int PIECES_VICTOIRE = 100;
    private final ApiClient client;

    private record JoueurDTO(Long id, String pseudo, Boolean estMembre) {}
    private record PartieDTO(Long id, JsonNode date, Integer nbJoueurs, Integer nbIA,
                             List<JoueurDTO> joueurs, String pseudoGagnant, Integer nbDefisGagnes) {}
    private record HistoriqueDTO(List<PartieDTO> parties) {}

    public ApiHistoryService(ApiClient client) {
        this.client = client;
    }

    @Override
    public List<GameHistory> recentes(User utilisateur) throws Exception {
        String reponse = client.requete("/api/membres/me/historique", null, 200, 204);
        // Le backend renvoie HTTP 204, sans corps, si le joueur n'a aucune partie.
        if (reponse.isBlank()) return List.of();

        var historique = client.json.readValue(reponse, HistoriqueDTO.class);
        if (historique == null || historique.parties() == null) {
            throw new IllegalStateException("Historique incomplet dans la réponse du serveur.");
        }
        return historique.parties().stream()
                .map(partie -> convertir(partie, utilisateur))
                .toList();
    }

    private GameHistory convertir(PartieDTO partie, User utilisateur) {
        if (partie == null || partie.id() == null || partie.joueurs() == null
                || partie.nbDefisGagnes() == null) {
            throw new IllegalStateException("Informations de partie manquantes.");
        }

        List<GameHistory.Participant> joueurs = partie.joueurs().stream()
                .map(this::convertirJoueur)
                .toList();

        String gagnant = partie.pseudoGagnant();
        boolean resultatConnu = gagnant != null && !gagnant.isBlank();
        boolean gagne = resultatConnu && gagnant.equals(utilisateur.pseudo());

        // Règle actuelle du backend : seul le gagnant reçoit 100 pièces.
        // On ne déduit rien si le résultat n'est pas renseigné.
        Integer pieces = resultatConnu ? (gagne ? PIECES_VICTOIRE : 0) : null;

        // Les gains de points et le détail des manches ne figurent pas encore dans le DTO.
        return new GameHistory(String.valueOf(partie.id()), lireDate(partie.date()), partie.nbDefisGagnes(),
                joueurs, gagnant, gagne, null, pieces, null);
    }

    private GameHistory.Participant convertirJoueur(JoueurDTO joueur) {
        if (joueur == null || joueur.id() == null || joueur.pseudo() == null
                || joueur.pseudo().isBlank() || joueur.estMembre() == null) {
            throw new IllegalStateException("Participant incomplet dans l'historique.");
        }
        return new GameHistory.Participant(joueur.id(), joueur.pseudo(), joueur.estMembre());
    }

    // LocalDateTime peut être sérialisé en texte ISO ou en tableau de composantes.
    private LocalDateTime lireDate(JsonNode date) {
        if (date == null || date.isNull()) return null;
        if (date.isTextual()) return LocalDateTime.parse(date.asText());
        if (date.isArray() && date.size() >= 5 && date.size() <= 7) {
            return LocalDateTime.of(date.get(0).asInt(), date.get(1).asInt(), date.get(2).asInt(),
                    date.get(3).asInt(), date.get(4).asInt(), date.path(5).asInt(0), date.path(6).asInt(0));
        }
        throw new IllegalStateException("Date de partie invalide.");
    }

    @Override
    public void signaler(User auteur, GameHistory.Participant joueur, String motif) throws Exception {
        if (!joueur.peutEtreSignalePar(auteur) || joueur.id() == null) {
            throw new IllegalArgumentException("Ce joueur ne peut pas être signalé.");
        }
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Motif obligatoire.");
        }

        // L'interface demande seulement un motif ; la description est facultative.
        String corps = client.json.writeValueAsString(Map.of(
                "idJoueurSignale", joueur.id(),
                "motif", motif.trim(),
                "description", ""
        ));
        client.requete("POST", "/api/signalements", corps, 201);
    }
}
