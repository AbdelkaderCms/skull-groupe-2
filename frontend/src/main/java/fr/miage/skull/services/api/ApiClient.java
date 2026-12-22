package fr.miage.skull.services.api;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

/**
 * Client HTTP commun aux services REST, avec sérialisation JSON et délais d’attente.
 */
public final class ApiClient {
    private final String base;
    // Une seule session JWT pour tous les services du backend.
    public static final class Session {
        private volatile String autorisation;
    }

    private final Session session;

    public void autorisation(String valeur) {
        session.autorisation = valeur;
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    final ObjectMapper json = new ObjectMapper();

    public ApiClient(String base) {
        this(base, new Session());
    }

    public ApiClient(String base, Session session) {
        this.session = session;
        this.base = base.replaceAll("/+$", "");
    }

    // La poignée de main WebSocket utilise le même JWT que les requêtes REST.
    CompletableFuture<WebSocket> ouvrirWebSocket(WebSocket.Listener ecouteur) {
        URI adresse = URI.create(base);
        String protocole = switch (adresse.getScheme()) {
            case "http" -> "ws";
            case "https" -> "wss";
            default -> throw new IllegalArgumentException("Adresse API invalide.");
        };
        String jeton = session.autorisation;
        if (jeton == null) throw new IllegalStateException("Aucune session authentifiée.");
        URI endpoint = URI.create(protocole + base.substring(adresse.getScheme().length()) + "/ws");
        return http.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .header("Authorization", jeton)
                .subprotocols("v12.stomp")
                .buildAsync(endpoint, ecouteur);
    }

    String hoteServeur() {
        return URI.create(base).getHost();
    }

    static final class ErreurHttp extends IllegalStateException {
        final int statut;

        ErreurHttp(int statut) {
            super("Réponse HTTP " + statut);
            this.statut = statut;
        }
    }

    static String pseudo(String valeur) {
        return URLEncoder.encode(valeur, StandardCharsets.UTF_8);
    }

    String requete(String chemin, String corps, int... attendus) throws Exception {
        return requete(corps == null ? "GET" : "POST", chemin, corps, attendus);
    }

    String requete(String methode, String chemin, String corps, int... attendus) throws Exception {
        var constructeurRequete = HttpRequest.newBuilder(URI.create(base + chemin)).timeout(Duration.ofSeconds(8)).header("Accept", "application/json");
        String jeton = session.autorisation;
        if (jeton != null) constructeurRequete.header("Authorization", jeton);
        if (corps != null) constructeurRequete.header("Content-Type", "application/json");
        constructeurRequete.method(methode, corps == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corps));
        var reponse = http.send(constructeurRequete.build(), HttpResponse.BodyHandlers.ofString());
        // Une réponse inattendue est remontée au contrôleur, sans simuler un succès.
        if (Arrays.stream(attendus).noneMatch(statut -> statut == reponse.statusCode()))
            throw new ErreurHttp(reponse.statusCode());
        return reponse.body();
    }
}
