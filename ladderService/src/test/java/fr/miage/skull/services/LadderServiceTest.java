package fr.miage.skull.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;

import fr.miage.skull.DTOs.HistoriqueResponseDTO;
import fr.miage.skull.Models.ScoreData;
import reactor.core.publisher.Mono;

// Tests de LadderService : le playerService et le gameService sont simulés.
// Le WebClient répond avec un JSON choisi selon le chemin demandé, sans vrai réseau,
// et on garde les requêtes envoyées pour vérifier ce que le service demande
class LadderServiceTest {

    // Requêtes envoyées aux (faux) services, dans l'ordre
    private final List<ClientRequest> requetes = new ArrayList<>();

    // Fabrique le service : "reponses" donne le JSON à renvoyer pour un chemin donné
    private LadderService serviceAvec(Function<String, String> reponses) {
        WebClient.Builder builder = WebClient.builder().exchangeFunction(requete -> {
            requetes.add(requete);
            String json = reponses.apply(requete.url().getPath());
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(json)
                    .build());
        });
        return new LadderService(builder, "http://player-service", "http://game-service");
    }

    // ---------- consulterHistorique ----------

    // L'historique est demandé au gameService pour le bon pseudo, et ses parties sont renvoyées
    @Test
    void consulterHistorique_demandeAuGameServiceEtRenvoieLesParties() {
        String json = "{\"parties\":[{\"id\":4,\"nbJoueurs\":3,\"nbIA\":1,\"pseudoGagnant\":\"jean123\","
                + "\"joueurs\":[],\"nbDefisGagnes\":2,\"pointsGagne\":10,\"monnaiesGagne\":5,\"manches\":[]}]}";
        LadderService service = serviceAvec(chemin -> json);

        HistoriqueResponseDTO historique = service.consulterHistorique("jean123");

        assertEquals("/api/game/internal/historique/jean123", requetes.get(0).url().getPath());
        assertEquals(1, historique.getParties().size());
        assertEquals("jean123", historique.getParties().get(0).getPseudoGagnant());
    }

    // ---------- consulterScores ----------

    // Pour chaque membre (playerService), on demande son nombre de victoires (gameService) et on garde l'ordre reçu
    @Test
    void consulterScores_associeChaqueMembreASesVictoires() {
        String membres = "[{\"id\":1,\"pseudo\":\"jean123\",\"points\":250,\"monnaie\":40,\"estBanni\":false,\"set\":1,\"setsPossedes\":[1]},"
                + "{\"id\":2,\"pseudo\":\"lea\",\"points\":100,\"monnaie\":10,\"estBanni\":false,\"set\":1,\"setsPossedes\":[1]}]";
        LadderService service = serviceAvec(chemin -> {
            if (chemin.equals("/api/internal/membres")) {
                return membres;
            }
            return chemin.contains("/jean123/") ? "{\"gagne\":3}" : "{\"gagne\":0}";
        });

        List<ScoreData> scores = service.consulterScores();

        assertEquals(2, scores.size());
        assertEquals("jean123", scores.get(0).getPseudo());
        assertEquals(250, scores.get(0).getPoints());
        assertEquals(3L, scores.get(0).getNbVictoires());
        assertEquals("lea", scores.get(1).getPseudo());
        assertEquals(0L, scores.get(1).getNbVictoires());
        assertEquals(3, requetes.size()); // 1 liste des membres + 1 demande de victoires par membre
    }

    // Aucun membre : liste vide, et aucune demande de victoires
    @Test
    void consulterScores_aucunMembre_renvoieListeVide() {
        LadderService service = serviceAvec(chemin -> "[]");

        assertTrue(service.consulterScores().isEmpty());
        assertEquals(1, requetes.size());
    }
}