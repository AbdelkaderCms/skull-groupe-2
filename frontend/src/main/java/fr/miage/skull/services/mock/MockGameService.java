package fr.miage.skull.services.mock;

import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.services.GameService;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/** Crée des parties fictives avec un identifiant local et les IA demandées. */
public final class MockGameService implements GameService {
    private final AtomicLong ids = new AtomicLong();

    public CreatedGame create(String pseudo, int playerCount, int botCount) {
        if (playerCount < 3 || playerCount > 6 || botCount < 0 || botCount >= playerCount) throw new IllegalArgumentException("Paramètres invalides");
        // Le créateur et les IA occupent les premières places ; les autres restent libres.
        Set<String> names = new LinkedHashSet<>();
        names.add(pseudo);
        for (int i = 0; i < botCount; i++) names.add("IA " + (i + 1));
        return new CreatedGame(ids.incrementAndGet(), Set.copyOf(names), playerCount, botCount);
    }
}
