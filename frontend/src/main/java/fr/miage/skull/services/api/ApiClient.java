package fr.miage.skull.services.api;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Client HTTP commun aux services REST, avec sérialisation JSON et délais d’attente.
 */
public final class ApiClient {
    private final String base;
    private volatile String autorisation;

    public void autorisation(String valeur) {
        autorisation = valeur;
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    final ObjectMapper json = new ObjectMapper();

    public ApiClient(String base) {
        this.base = base.replaceAll("/+$", "");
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

    String requete(String chemin, String corps, int attendu) throws Exception {
        return requete(corps == null ? "GET" : "POST", chemin, corps, attendu);
    }

    String requete(String methode, String chemin, String corps, int attendu) throws Exception {
        var constructeurRequete = HttpRequest.newBuilder(URI.create(base + chemin)).timeout(Duration.ofSeconds(8)).header("Accept", "application/json");
        String jeton = autorisation;
        if (jeton != null) constructeurRequete.header("Authorization", jeton);
        if (corps != null) constructeurRequete.header("Content-Type", "application/json");
        constructeurRequete.method(methode, corps == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corps));
        var reponse = http.send(constructeurRequete.build(), HttpResponse.BodyHandlers.ofString());
        // Une réponse inattendue est remontée au contrôleur, sans simuler un succès.
        if (reponse.statusCode() != attendu)
            throw new ErreurHttp(reponse.statusCode());
        return reponse.body();
    }
}
