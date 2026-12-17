package fr.miage.skull.services.mock;

import fr.miage.skull.models.AvailableGame;
import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.services.GameService;

import java.util.*;

/**
 * Parties conservées en mémoire dans cette instance du client uniquement.
 */
public final class MockGameService implements GameService {
    // Les participants sont modifiables, les identités des IA restent fixes.
    private record Room(int capacite, int ia, Set<String> participants, Set<String> pseudosIA) {
    }

    private final Map<Long, Room> salles = new LinkedHashMap<>();
    private long prochainId;

    // Salles fictives pour tester la recherche sans serveur.
    public MockGameService() {
        creer("Paul", 4, 1);
        creer("Jean", 4, 1);
        creer("Léa", 6, 2);
        creer("Sarah", 5, 2);
        creer("Bob", 3, 0);
        creer("Alice", 4, 1);
        creer("Nora", 6, 0);
    }

    @Override
    public synchronized CreatedGame creer(String pseudo, int nombreJoueurs, int nombreIA) {
        if (pseudo.isBlank() || nombreJoueurs < 3 || nombreJoueurs > 6 || nombreIA < 0 || nombreIA >= nombreJoueurs)
            throw new IllegalArgumentException("Paramètres invalides");
        Set<String> noms = new LinkedHashSet<>();
        noms.add(pseudo);
        Set<String> pseudosIA = new HashSet<>();
        for (int i = 1; i <= nombreIA; i++) {
            String nom = "IA " + i;
            while (noms.contains(nom)) nom += " (bot)";
            noms.add(nom);
            pseudosIA.add(nom);
        }
        long id = ++prochainId;
        Room salle = new Room(nombreJoueurs, nombreIA, noms, Set.copyOf(pseudosIA));
        salles.put(id, salle);
        return instantane(id, salle);
    }

    @Override
    public synchronized List<AvailableGame> disponibles() {
        return salles.entrySet().stream()
                .filter(entree -> entree.getValue().participants().size() < entree.getValue().capacite())
                .map(entree -> {
                    Room salle = entree.getValue();
                    return new AvailableGame(entree.getKey(), Set.copyOf(salle.participants()), salle.participants().size(), salle.capacite(), salle.ia());
                }).toList();
    }

    @Override
    public synchronized CreatedGame rejoindre(long id, String pseudo) {
        Room salle = salles.get(id);
        if (salle == null || pseudo.isBlank()) throw new IllegalArgumentException("Partie indisponible.");
        if (salle.participants().contains(pseudo))
            throw new IllegalStateException("Ce pseudo est déjà présent dans la salle.");
        if (salle.participants().size() >= salle.capacite()) throw new IllegalStateException("La partie est complète.");
        salle.participants().add(pseudo);
        return instantane(id, salle);
    }

    @Override
    public synchronized void quitter(long id, String pseudo) {
        Room salle = salles.get(id);
        if (salle == null) return;
        // Même règle que sur le serveur : une salle sans joueur humain est supprimée.
        if (salle.pseudosIA().contains(pseudo)) return;
        salle.participants().remove(pseudo);
        if (salle.participants().size() == salle.pseudosIA().size()) salles.remove(id);
    }

    /**
     * Identités des IA créées dans cette salle, indépendamment du pseudo des humains.
     */
    public synchronized Set<String> pseudosIA(long id) {
        Room salle = salles.get(id);
        return salle == null ? Set.of() : salle.pseudosIA();
    }

    // Copie les participants pour ne pas exposer la collection interne.
    private CreatedGame instantane(long id, Room salle) {
        return new CreatedGame(id, Set.copyOf(salle.participants()), salle.capacite(), salle.ia(), salle.pseudosIA());
    }
}
