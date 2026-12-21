package Endpoints;

import skull.GlobalExceptionHandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

import skull.Main;

// Tests WebClient des endpoints Ladder et Player.
// On démarre VRAIMENT l'application (sur un port libre) et on l'appelle en HTTP avec un WebClient,
// comme le ferait le front. Il faut donc que la base Postgres tourne : docker compose up -d
// Chaque test crée ses propres membres avec des pseudos uniques, pour ne pas dépendre de la base.
@SpringBootTest(classes = Main.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LadderPlayerWebClientTest {

    @LocalServerPort
    private int port; // port choisi au hasard par Spring pour ce test

    private WebClient client; 

    private String pseudo; // pseudo du membre créé pour le test en cours
    private String token;  // son jeton, sous la forme "Bearer xxxxx"

    // Réponse HTTP simplifiée : le code de statut et le corps sous forme de texte
    private record Reponse(int statut, String corps) { }

    // Avant chaque test : on prépare le client, puis on inscrit et on connecte un membre tout neuf
    @BeforeEach
    void preparer() {
        client = WebClient.create("http://localhost:" + port);
        pseudo = pseudoUnique();
        assertEquals(201, inscrire(pseudo).statut());
        token = connecter(pseudo);
    }

    // ---------- méthodes utilitaires ----------

    // Fabrique un pseudo différent à chaque appel (la base garde les membres entre deux exécutions)
    private String pseudoUnique() {
        String fin = String.valueOf(System.nanoTime());
        return "wc" + fin.substring(fin.length() - 8);
    }

    // Envoie une requête et renvoie le statut et le corps ; jeton et corps JSON sont facultatifs (null)
    private Reponse appeler(HttpMethod methode, String chemin, String jeton, String json) {
        WebClient.RequestBodySpec requete = client.method(methode).uri(chemin);
        if (jeton != null) {
            requete.header("Authorization", jeton);
        }
        if (json != null) {
            requete.contentType(MediaType.APPLICATION_JSON).bodyValue(json);
        }
        return requete.exchangeToMono(reponse -> reponse.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(corps -> new Reponse(reponse.statusCode().value(), corps)))
                .block();
    }

    // POST /api/membres : inscrit un membre
    private Reponse inscrire(String pseudoMembre) {
        String json = "{\"pseudo\":\"" + pseudoMembre + "\",\"mail\":\"" + pseudoMembre + "@test.fr\",\"mdp\":\"motdepasse\"}";
        return appeler(HttpMethod.POST, "/api/membres", null, json);
    }

    // POST /api/login : renvoie le jeton "Bearer xxxxx"
    private String connecter(String pseudoMembre) {
        Reponse reponse = appeler(HttpMethod.POST, "/api/login", null,
                "{\"pseudo\":\"" + pseudoMembre + "\",\"mdp\":\"motdepasse\"}");
        assertEquals(200, reponse.statut());
        return reponse.corps();
    }

    // Lit l'identifiant du membre connecté dans la réponse de GET /api/membres/me
    private long identifiantDe(String jeton) {
        Reponse reponse = appeler(HttpMethod.GET, "/api/membres/me", jeton, null);
        Matcher m = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(reponse.corps());
        assertTrue(m.find(), "l'id est absent de : " + reponse.corps());
        return Long.parseLong(m.group(1));
    }

    // ---------- inscription et connexion ----------

    // POST /api/membres avec un nouveau pseudo : 201
    @Test
    void inscription_nouveauMembre_renvoie201() {
        assertEquals(201, inscrire(pseudoUnique()).statut());
    }

    // POST /api/membres avec un pseudo déjà pris : 409
    @Test
    void inscription_pseudoDejaPris_renvoie409() {
        assertEquals(409, inscrire(pseudo).statut());
    }

    // POST /api/login avec les bons identifiants : 200 et un jeton "Bearer ..."
    @Test
    void connexion_valide_renvoieUnJeton() {
        assertTrue(token.startsWith("Bearer "), "jeton reçu : " + token);
    }

    // POST /api/login avec un mauvais mot de passe : 401
    @Test
    void connexion_mauvaisMotDePasse_renvoie401() {
        Reponse reponse = appeler(HttpMethod.POST, "/api/login", null,
                "{\"pseudo\":\"" + pseudo + "\",\"mdp\":\"fauxmotdepasse\"}");
        assertEquals(401, reponse.statut());
    }

    // ---------- Player : GET /api/membres/me ----------

    // GET /api/membres/me avec un jeton valide : 200 et les infos du membre connecté
    @Test
    void membresMe_avecJeton_renvoie200() {
        Reponse reponse = appeler(HttpMethod.GET, "/api/membres/me", token, null);
        assertEquals(200, reponse.statut());
        assertTrue(reponse.corps().contains(pseudo));
        assertTrue(reponse.corps().contains("points"));
        assertTrue(reponse.corps().contains("monnaie"));
    }

    // GET /api/membres/me sans jeton : refusé (selon la configuration, Spring renvoie 401 ou 403)
    @Test
    void membresMe_sansJeton_estRefuse() {
        int statut = appeler(HttpMethod.GET, "/api/membres/me", null, null).statut();
        assertTrue(statut == 401 || statut == 403, "statut reçu : " + statut);
    }

    // ---------- Ladder ----------

    // GET /api/membres/me/historique pour un membre qui n'a joué aucune partie : 204
    @Test
    void historique_membreSansPartie_renvoie204() {
        assertEquals(204, appeler(HttpMethod.GET, "/api/membres/me/historique", token, null).statut());
    }

    // GET /api/membres/me/historique sans jeton : refusé
    @Test
    void historique_sansJeton_estRefuse() {
        int statut = appeler(HttpMethod.GET, "/api/membres/me/historique", null, null).statut();
        assertTrue(statut == 401 || statut == 403, "statut reçu : " + statut);
    }

    // GET /api/membres/scores : 200, objet {"scores": [...]} qui contient le nouveau membre
    @Test
    void scores_avecJeton_renvoie200EtContientLeMembre() {
        Reponse reponse = appeler(HttpMethod.GET, "/api/membres/scores", token, null);
        assertEquals(200, reponse.statut());
        assertTrue(reponse.corps().contains("\"scores\""));
        assertTrue(reponse.corps().contains(pseudo));
    }

    // ---------- Player : signalements et bannissement ----------

    // POST /api/signalements contre un autre membre existant : 201 avec l'identifiant du signalement
    @Test
    void signalement_membreExistant_renvoie201() {
        String autrePseudo = pseudoUnique();
        assertEquals(201, inscrire(autrePseudo).statut());
        long idAutre = identifiantDe(connecter(autrePseudo));

        Reponse reponse = appeler(HttpMethod.POST, "/api/signalements", token,
                "{\"idJoueurSignale\":" + idAutre + ",\"motif\":\"Triche\",\"description\":\"Test WebClient\"}");

        assertEquals(201, reponse.statut());
        assertNotNull(reponse.corps());
        assertTrue(reponse.corps().contains("signalementId"));
    }

    // POST /api/signalements contre un membre qui n'existe pas : 404
    @Test
    void signalement_membreInconnu_renvoie404() {
        Reponse reponse = appeler(HttpMethod.POST, "/api/signalements", token,
                "{\"idJoueurSignale\":999999999,\"motif\":\"Triche\",\"description\":\"Test WebClient\"}");
        assertEquals(404, reponse.statut());
    }

    // GET /api/signalements par un membre normal (pas administrateur) : 403
    @Test
    void consulterSignalements_nonAdmin_renvoie403() {
        assertEquals(403, appeler(HttpMethod.GET, "/api/signalements", token, null).statut());
    }

    // PATCH /api/membres/{id}/banni par un membre normal (pas administrateur) : 403
    @Test
    void bannir_nonAdmin_renvoie403() {
        long monId = identifiantDe(token);
        Reponse reponse = appeler(HttpMethod.PATCH, "/api/membres/" + monId + "/banni", token,
                "{\"EstBanni\":true}");
        assertEquals(403, reponse.statut());
    }



    // ---------- Cas supplémentaires : identifiants inconnus et refus sans connexion ----------

    // POST /api/login avec un pseudo qui n'existe pas : 401
    @Test
    void connexion_pseudoInconnu_renvoie401() {
        Reponse reponse = appeler(HttpMethod.POST, "/api/login", null,
                "{\"pseudo\":\"" + pseudoUnique() + "\",\"mdp\":\"motdepasse\"}");
        assertEquals(401, reponse.statut());
    }

    // GET /api/membres/scores sans jeton : refusé
    @Test
    void scores_sansJeton_estRefuse() {
        int statut = appeler(HttpMethod.GET, "/api/membres/scores", null, null).statut();
        assertTrue(statut == 401 || statut == 403, "statut reçu : " + statut);
    }

    // POST /api/signalements sans jeton : refusé
    @Test
    void signalement_sansJeton_estRefuse() {
        int statut = appeler(HttpMethod.POST, "/api/signalements", null,
                "{\"idJoueurSignale\":1,\"motif\":\"Triche\",\"description\":\"Test WebClient\"}").statut();
        assertTrue(statut == 401 || statut == 403, "statut reçu : " + statut);
    }
}