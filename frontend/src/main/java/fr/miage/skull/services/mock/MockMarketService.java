package fr.miage.skull.services.mock;

import fr.miage.skull.models.MarketSet;
import fr.miage.skull.services.MarketService;

import java.util.*;

/** Simule le catalogue, les achats et le set équipé indépendamment pour chaque joueur. */
public final class MockMarketService implements MarketService {
    private static final Map<Integer, Integer> PRICES = Map.of(1, 0, 2, 0, 3, 350, 4, 350);

    // État propre à chaque joueur ; réinitialisé au redémarrage.
    private static final class State {
        int coins = 1240;
        int equipped = 2;
        final Set<Integer> owned = new HashSet<>(Set.of(1, 2));
    }

    private final Map<String, State> states = new HashMap<>();

    private State state(String pseudo) {
        // Crée le profil marketplace au premier accès.
        return states.computeIfAbsent(pseudo, key -> new State());
    }

    @Override
    public synchronized List<MarketSet> list(String pseudo) {
        State state = state(pseudo);
        return PRICES.keySet().stream().sorted()
                .map(id -> new MarketSet(id, PRICES.get(id), state.owned.contains(id), state.equipped == id))
                .toList();
    }

    @Override
    public boolean supportsChanges() {
        return true;
    }

    @Override
    public synchronized void buy(String pseudo, int id) {
        State state = state(pseudo);
        Integer price = PRICES.get(id);
        if (price == null) throw new IllegalArgumentException("Set inconnu");
        if (state.owned.contains(id)) throw new IllegalStateException("Set déjà possédé");
        if (state.coins < price) throw new IllegalStateException("Solde insuffisant");
        // Le débit intervient seulement après toutes les vérifications.
        state.coins -= price;
        state.owned.add(id);
    }

    @Override
    public synchronized void equip(String pseudo, int id) {
        State state = state(pseudo);
        if (!state.owned.contains(id)) throw new IllegalStateException("Set non possédé");
        state.equipped = id;
    }

    @Override
    public synchronized int balance(String pseudo, int initial) {
        return state(pseudo).coins;
    }

    @Override
    public synchronized int equipped(String pseudo) {
        return state(pseudo).equipped;
    }
}
