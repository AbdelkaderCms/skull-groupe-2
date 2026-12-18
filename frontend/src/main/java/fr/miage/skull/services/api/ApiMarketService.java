package fr.miage.skull.services.api;

import fr.miage.skull.models.MarketSet;
import fr.miage.skull.services.MarketService;

import java.util.List;

/**
 * Catalogue, achat et équipement via le backend.
 */
public final class ApiMarketService implements MarketService {
    private final ApiClient client;

    public ApiMarketService(ApiClient client) {
        this.client = client;
    }

    public List<MarketSet> lister(String pseudo) throws Exception {
        return List.of(client.json.readValue(client.requete("/api/market", null, 200), MarketSet[].class));
    }
    @Override
    public boolean autoriseModifications() {
        return true;
    }

    @Override
    public void acheter(String pseudo, int id) throws Exception {
        client.requete("PATCH", "/api/market?aspectID=" + id, null, 200);
    }

    @Override
    public void equiper(String pseudo, int id) throws Exception {
        client.requete("PATCH", "/api/market/courant?aspectID=" + id, null, 200);
    }
}
