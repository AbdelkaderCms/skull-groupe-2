package fr.miage.skull.services.api;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Client HTTP commun aux services REST, avec sérialisation JSON et délais d’attente. */
public final class ApiClient {
    private final String base;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    final ObjectMapper json = new ObjectMapper();

    public ApiClient(String base) {
        this.base = base.replaceAll("/+$", "");
    }

    static String pseudo(String valeur) {
        return URLEncoder.encode(valeur, StandardCharsets.UTF_8);
    }

    String requete(String chemin, String corps, int attendu) throws Exception {
        var constructeurRequete = HttpRequest.newBuilder(URI.create(base + chemin)).timeout(Duration.ofSeconds(8)).header("Accept", "application/json");
        // Les routes intégrées utilisent GET sans corps ou POST avec JSON.
        if (corps == null) constructeurRequete.GET();
        else constructeurRequete.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(corps));
        var reponse = http.send(constructeurRequete.build(), HttpResponse.BodyHandlers.ofString());
        // Une réponse inattendue est remontée au contrôleur, sans simuler un succès.
        if (reponse.statusCode() != attendu)
            throw new IllegalStateException("Réponse HTTP " + reponse.statusCode() + " (attendu : " + attendu + ")");
        return reponse.body();
    }
}
