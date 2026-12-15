package fr.miage.skull.services.api;

import fr.miage.skull.models.MarketSet;
import fr.miage.skull.services.MarketService;

import java.util.List;

/**
 * Lecture du catalogue via le backend ; les achats ne sont pas encore intégrés.
 */
public final class ApiMarketService implements MarketService {
    private final ApiClient client;

    public ApiMarketService(ApiClient client) {
        this.client = client;
    }

    public List<MarketSet> lister(String pseudo) throws Exception {
        return List.of(client.json.readValue(client.requete("/api/market?pseudo=" + ApiClient.pseudo(pseudo), null, 200), MarketSet[].class));
    }
}
