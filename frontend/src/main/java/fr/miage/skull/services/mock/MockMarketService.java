package fr.miage.skull.services.mock;

import fr.miage.skull.models.MarketSet;
import fr.miage.skull.services.MarketService;

import java.util.*;

/**
 * Simule le catalogue, les achats et le set équipé indépendamment pour chaque joueur.
 */
public final class MockMarketService implements MarketService {
    private static final Map<Integer, Integer> PRIX = Map.of(1, 0, 2, 0, 3, 350, 4, 350);

    // État propre à chaque joueur ; réinitialisé au redémarrage.
    private static final class State {
        int pieces = 1240;
        int equipe = 2;
        final Set<Integer> possedes = new HashSet<>(Set.of(1, 2));
    }

    private final Map<String, State> etats = new HashMap<>();

    private State etat(String pseudo) {
        // Crée le profil marketplace au premier accès.
        return etats.computeIfAbsent(pseudo, cle -> new State());
    }

    @Override
    public synchronized List<MarketSet> lister(String pseudo) {
        State etat = etat(pseudo);
        return PRIX.keySet().stream().sorted()
                .map(id -> new MarketSet(id, PRIX.get(id), etat.possedes.contains(id), etat.equipe == id))
                .toList();
    }

    @Override
    public boolean autoriseModifications() {
        return true;
    }

    @Override
    public synchronized void acheter(String pseudo, int id) {
        State etat = etat(pseudo);
        Integer prix = PRIX.get(id);
        if (prix == null) throw new IllegalArgumentException("Set inconnu");
        if (etat.possedes.contains(id)) throw new IllegalStateException("Set déjà possédé");
        if (etat.pieces < prix) throw new IllegalStateException("Solde insuffisant");
        // Le débit intervient seulement après toutes les vérifications.
        etat.pieces -= prix;
        etat.possedes.add(id);
    }

    @Override
    public synchronized void equiper(String pseudo, int id) {
        State etat = etat(pseudo);
        if (!etat.possedes.contains(id)) throw new IllegalStateException("Set non possédé");
        etat.equipe = id;
    }

    @Override
    public synchronized int solde(String pseudo, int initial) {
        return etat(pseudo).pieces;
    }

    @Override
    public synchronized int equipe(String pseudo) {
        return etat(pseudo).equipe;
    }
}
