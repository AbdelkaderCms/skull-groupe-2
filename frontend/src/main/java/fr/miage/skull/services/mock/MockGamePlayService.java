package fr.miage.skull.services.mock;

import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.models.GamePhase;
import fr.miage.skull.models.GameState;
import fr.miage.skull.models.Tile;
import fr.miage.skull.services.GamePlayService;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Moteur local : les piles secrètes ne quittent jamais ce service.
 */
public final class MockGamePlayService implements GamePlayService {
    // État privé : deck = tuiles possédées, hand = tuiles jouables, pile = tuiles posées.
    private static final class Player {
        final String nom;
        final List<Tile> tuilesPossedees = new ArrayList<>(List.of(Tile.values()));
        final List<Tile> main = new ArrayList<>(), pile = new ArrayList<>();
        int defisReussis;
        boolean retire;

        Player(String nom) {
            this.nom = nom;
        }
    }

    private final long id;
    private final String joueurLocal;
    private final List<Player> joueurs = new ArrayList<>();
    private final Random hasard = new Random();
    private final List<GameState.TuileRetournee> tuilesRetournees = new ArrayList<>();
    private GamePhase phase;
    private int manche, tour, enchere, encherisseur = -1;
    private String message = "", gagnant;
    private Tile tuilePerdue;

    public MockGamePlayService(CreatedGame partie, String joueurLocal) {
        if (partie.nbJoueurs() < 3 || partie.nbJoueurs() > 6 || partie.pseudoJoueurs().size() != partie.nbJoueurs()
                || !partie.pseudoJoueurs().contains(joueurLocal))
            throw new IllegalArgumentException("Salle incomplète ou invalide");
        id = partie.id();
        this.joueurLocal = joueurLocal;
        joueurs.add(new Player(joueurLocal));
        partie.pseudoJoueurs().stream().filter(nom -> !nom.equals(joueurLocal)).sorted().forEach(nom -> joueurs.add(new Player(nom)));
        nouvelleManche();
    }

    private Player joueurActuel() {
        return joueurs.get(tour);
    }

    private int total() {
        return joueurs.stream().mapToInt(joueur -> joueur.pile.size()).sum();
    }

    private long actifs() {
        return joueurs.stream().filter(joueur -> !joueur.tuilesPossedees.isEmpty()).count();
    }

    // Les tuiles perdues restent absentes du deck lors des manches suivantes.
    private void nouvelleManche() {
        manche++;
        enchere = 0;
        encherisseur = -1;
        tuilesRetournees.clear();
        tuilePerdue = null;
        for (Player joueur : joueurs) {
            joueur.main.clear();
            joueur.main.addAll(joueur.tuilesPossedees);
            joueur.pile.clear();
            joueur.retire = false;
        }
        while (joueurActuel().tuilesPossedees.isEmpty()) tour = (tour + 1) % joueurs.size();
        phase = GamePhase.PREMIERE_TUILE;
        message = "Première pose obligatoire";
    }

    // Ignore les joueurs éliminés et, pendant les enchères, ceux qui se sont retirés.
    private void suivant() {
        do {
            tour = (tour + 1) % joueurs.size();
        }
        while (joueurActuel().tuilesPossedees.isEmpty() || (phase == GamePhase.ENCHERES && joueurActuel().retire));
    }

    private void verifier(boolean valide) {
        if (!valide) throw new IllegalStateException("Action non autorisée");
    }

    // Construit un instantané sans exposer les piles secrètes adverses.
    @Override
    public GameState etat() {
        Player moi = joueurs.getFirst();
        return new GameState(id, manche, phase, joueurActuel().nom, encherisseur < 0 ? null : joueurs.get(encherisseur).nom, enchere,
                joueurs.stream().map(joueur -> new GameState.Player(joueur.nom, joueur.tuilesPossedees.size(), joueur.defisReussis, joueur.pile.size(), joueur.retire)).toList(),
                List.copyOf(moi.main), List.copyOf(tuilesRetournees), phase == GamePhase.DEFI ? cibles() : List.of(), message, gagnant, tuilePerdue);
    }

    // Le challenger doit épuiser sa propre pile avant de retourner les autres.
    private List<String> cibles() {
        if (!joueurActuel().pile.isEmpty()) return List.of(joueurActuel().nom);
        return joueurs.stream().filter(joueur -> !joueur.pile.isEmpty()).map(joueur -> joueur.nom).toList();
    }

    @Override
    public void poser(Tile tuile) {
        verifier(joueurActuel().nom.equals(joueurLocal));
        poserInterne(tuile);
    }

    // La première phase se termine lorsque tous les joueurs actifs ont posé.
    private void poserInterne(Tile tuile) {
        verifier((phase == GamePhase.PREMIERE_TUILE || phase == GamePhase.POSE) && joueurActuel().main.contains(tuile));
        joueurActuel().main.remove(tuile);
        joueurActuel().pile.add(tuile);
        suivant();
        if (phase == GamePhase.PREMIERE_TUILE && joueurs.stream().allMatch(joueur -> joueur.tuilesPossedees.isEmpty() || !joueur.pile.isEmpty())) {
            phase = GamePhase.POSE;
            message = "Pose ou première enchère";
        }
    }

    @Override
    public void enchere(int valeur) {
        verifier(joueurActuel().nom.equals(joueurLocal));
        encherirInterne(valeur);
    }

    // Une enchère maximale déclenche immédiatement le défi.
    private void encherirInterne(int valeur) {
        verifier((phase == GamePhase.POSE || phase == GamePhase.ENCHERES) && valeur > enchere && valeur <= total());
        enchere = valeur;
        encherisseur = tour;
        phase = GamePhase.ENCHERES;
        message = "Surenchère ou retrait";
        if (enchere == total()) commencerDefi();
        else suivant();
    }

    @Override
    public void passer() {
        verifier(joueurActuel().nom.equals(joueurLocal));
        passerInterne();
    }

    // Le dernier enchérisseur encore en lice réalise le défi.
    private void passerInterne() {
        verifier(phase == GamePhase.ENCHERES && tour != encherisseur);
        joueurActuel().retire = true;
        if (joueurs.stream().filter(joueur -> !joueur.tuilesPossedees.isEmpty() && !joueur.retire).count() == 1)
            commencerDefi();
        else suivant();
    }

    private void commencerDefi() {
        tour = encherisseur;
        phase = GamePhase.DEFI;
        message = "Retournez les tuiles";
    }

    @Override
    public void retourner(String proprietaire) {
        verifier(joueurActuel().nom.equals(joueurLocal));
        retournerInterne(proprietaire);
    }

    // Retourne la dernière tuile posée ; seul le joueur local voit sa propre perte.
    private void retournerInterne(String proprietaire) {
        verifier(phase == GamePhase.DEFI && cibles().contains(proprietaire));
        Player cible = joueurs.stream().filter(joueur -> joueur.nom.equals(proprietaire)).findFirst().orElseThrow();
        Tile tuile = cible.pile.removeLast();
        tuilesRetournees.add(new GameState.TuileRetournee(tuile, joueurLocal.equals(proprietaire)));
        if (tuile == Tile.CRANE) {
            Tile perdue = joueurActuel().tuilesPossedees.remove(hasard.nextInt(joueurActuel().tuilesPossedees.size()));
            if (joueurActuel().nom.equals(joueurLocal)) tuilePerdue = perdue;
            message = joueurActuel().nom + " a retourné un crâne et perd une tuile.";
            terminerManche();
        } else if (tuilesRetournees.size() >= enchere && joueurActuel().pile.isEmpty()) {
            joueurActuel().defisReussis++;
            message = joueurActuel().nom + " réussit son défi !";
            terminerManche();
        }
    }

    // Vérifie les deux conditions de victoire avant de présenter le résultat.
    private void terminerManche() {
        if (joueurActuel().defisReussis == 2) gagnant = joueurActuel().nom;
        else if (actifs() == 1)
            gagnant = joueurs.stream().filter(joueur -> !joueur.tuilesPossedees.isEmpty()).findFirst().orElseThrow().nom;
        phase = GamePhase.RESULTAT_MANCHE;
    }

    @Override
    public void continuer() {
        verifier(phase == GamePhase.RESULTAT_MANCHE);
        if (gagnant != null) phase = GamePhase.TERMINE;
        else nouvelleManche();
    }

    /**
     * Les autres participants utilisent les probabilités proposées dans le sujet.
     */
    @Override
    public void simulerAdversaire() {
        verifier(!joueurActuel().nom.equals(joueurLocal));
        switch (phase) {
            case PREMIERE_TUILE -> poserInterne(tuileAleatoire());
            case POSE -> {
                if (!joueurActuel().main.isEmpty() && hasard.nextDouble() < .8) poserInterne(tuileAleatoire());
                else encherirInterne(joueurActuel().pile.size());
            }
            case ENCHERES -> {
                double probabilite = joueurActuel().pile.contains(Tile.CRANE) ? .2 : .7;
                if (enchere < total() && hasard.nextDouble() < probabilite) encherirInterne(enchere + 1);
                else passerInterne();
            }
            case DEFI -> {
                List<String> choix = cibles();
                retournerInterne(choix.get(hasard.nextInt(choix.size())));
            }
            default -> throw new IllegalStateException("Aucune action adverse attendue");
        }
    }

    private Tile tuileAleatoire() {
        return joueurActuel().main.get(hasard.nextInt(joueurActuel().main.size()));
    }
}
