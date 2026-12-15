package fr.miage.skull.services.api;

import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.services.GameService;

import java.util.Map;

/**
 * Création de partie via le contrat REST actuellement connu.
 */
public final class ApiGameService implements GameService {
    private final ApiClient client;

    public ApiGameService(ApiClient client) {
        this.client = client;
    }

    public CreatedGame creer(String pseudo, int nbJoueurs, int nbIA) throws Exception {
        if (nbJoueurs < 3 || nbJoueurs > 6 || nbIA < 0 || nbIA >= nbJoueurs)
            throw new IllegalArgumentException("Nombre de joueurs ou IA invalide");
        var corps = client.json.writeValueAsString(Map.of("nbJoueurs", nbJoueurs, "nbIA", nbIA));
        var resultat = client.json.readValue(client.requete("/api/game?pseudo=" + ApiClient.pseudo(pseudo), corps, 201), CreatedGame.class);
        // Vérifie la cohérence de la réponse avant d’ouvrir la salle d’attente.
        if (resultat.id() <= 0 || resultat.nbJoueurs() != nbJoueurs || resultat.nbIA() != nbIA || resultat.pseudoJoueurs() == null || !resultat.pseudoJoueurs().contains(pseudo))
            throw new IllegalStateException("Partie créée côté serveur, réponse incohérente : vérifier avant de réessayer.");
        return resultat;
    }
}
