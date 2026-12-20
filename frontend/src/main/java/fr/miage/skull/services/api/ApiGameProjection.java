package fr.miage.skull.services.api;

import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.models.GamePhase;
import fr.miage.skull.models.GameState;
import fr.miage.skull.models.Tile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * État d'affichage reconstitué à partir des notifications du serveur.
 * Les identifiants de tuiles adverses posées ne sont pas conservés.
 */
public final class ApiGameProjection {
    private static final class Participant {
        int restantes = 4;
        int posees;
        int defis;
        boolean passe;
    }

    private final long id;
    private final String moi;
    private final Map<String, Participant> joueurs = new LinkedHashMap<>();
    // Convention commune au backend : crâne 0, fleurs 1 à 3.
    private final List<Integer> tuilesPossedees = new ArrayList<>(List.of(0, 1, 2, 3));
    private final List<Integer> main = new ArrayList<>();
    private final List<Tile> revelees = new ArrayList<>();
    private int manche, enchere;
    private String tour = "", encherisseur, gagnant;
    private String message = "En attente du début de manche";
    private String resultatPrecedent = "";
    private GamePhase phase = GamePhase.PREMIERE_TUILE;
    private Tile tuilePerdue;
    private Integer pointsGagnes, monnaieGagnee;

    public ApiGameProjection(CreatedGame partie, String moi) {
        if (partie.pseudoJoueurs().size() != partie.nbJoueurs() || !partie.pseudoJoueurs().contains(moi))
            throw new IllegalStateException("Liste de joueurs incomplète.");
        this.id = partie.id();
        this.moi = moi;
        joueurs.put(moi, new Participant());
        partie.pseudoJoueurs().stream().filter(nom -> !nom.equals(moi)).sorted()
                .forEach(nom -> joueurs.put(nom, new Participant()));
    }

    private Participant joueur(String pseudo) {
        Participant participant = joueurs.get(pseudo);
        if (participant == null) throw new IllegalStateException("Joueur inconnu dans une notification : " + pseudo);
        return participant;
    }

    private void verifier(boolean condition, String erreur) {
        if (!condition) throw new IllegalStateException(erreur);
    }

    // Seul le serveur choisit le joueur suivant. Un tour attribué à un éliminé est incohérent.
    private void verifierJoueurActif(String pseudo) {
        verifier(joueur(pseudo).restantes > 0, "Tour attribué à un joueur éliminé : " + pseudo);
    }

    public static Tile type(int idTuile) {
        if (idTuile < 0 || idTuile > 3) throw new IllegalArgumentException("Identifiant de tuile invalide.");
        return idTuile == 0 ? Tile.CRANE : Tile.FLEUR;
    }

    public synchronized void debutManche(String pseudo) {
        verifierJoueurActif(pseudo);
        verifier(manche == 0 || phase == GamePhase.RESULTAT_MANCHE, "Début de manche inattendu.");
        manche++;
        tour = pseudo;
        encherisseur = null;
        enchere = 0;
        revelees.clear();
        main.clear();
        main.addAll(tuilesPossedees);
        tuilePerdue = null;
        joueurs.values().forEach(joueur -> {
            joueur.posees = 0;
            joueur.passe = false;
        });
        phase = GamePhase.PREMIERE_TUILE;
        message = resultatPrecedent.isBlank() ? "Première pose obligatoire" : resultatPrecedent + " Première pose obligatoire.";
        resultatPrecedent = "";
    }

    public synchronized void prochainJoueur(String pseudo) {
        verifierJoueurActif(pseudo);
        verifier(manche > 0 && phase != GamePhase.TERMINE && phase != GamePhase.RESULTAT_MANCHE,
                "Changement de joueur hors manche.");
        tour = pseudo;
    }

    public synchronized void pose(String pseudo, Integer idTuile) {
        Participant participant = joueur(pseudo);
        verifier(phase == GamePhase.PREMIERE_TUILE || phase == GamePhase.POSE, "Pose reçue hors phase de pose.");
        verifier(participant.posees < participant.restantes, "Nombre de poses incohérent.");
        if (moi.equals(pseudo)) {
            verifier(idTuile != null && main.remove(idTuile), "Tuile personnelle posée inconnue.");
        }
        // Pour un adversaire, l'identifiant reçu n'est ni enregistré ni affiché.
        participant.posees++;
        tour = "";
        // Le résultat de la manche précédente reste visible jusqu'à la première pose seulement.
        if (phase == GamePhase.PREMIERE_TUILE) message = "Première pose obligatoire";
        if (joueurs.values().stream().allMatch(j -> j.restantes == 0 || j.posees > 0)) {
            phase = GamePhase.POSE;
            message = "Pose ou première enchère";
        }
    }

    public synchronized void enchere(String pseudo, int valeur) {
        joueur(pseudo);
        verifier(phase == GamePhase.POSE || phase == GamePhase.ENCHERES, "Enchère hors phase autorisée.");
        verifier(valeur > enchere && valeur <= etat().totalTuilesPosees(), "Enchère reçue incohérente.");
        enchere = valeur;
        encherisseur = pseudo;
        phase = GamePhase.ENCHERES;
        tour = "";
        message = "Surenchère ou retrait";
    }

    public synchronized void passe(String pseudo) {
        Participant participant = joueur(pseudo);
        verifier(phase == GamePhase.ENCHERES && !participant.passe, "Passage de tour incohérent.");
        participant.passe = true;
        tour = "";
    }

    public synchronized void finEnchere(String pseudo) {
        joueur(pseudo);
        verifier(enchere > 0 && pseudo.equals(encherisseur), "Challenger incohérent.");
        encherisseur = pseudo;
        tour = pseudo;
        phase = GamePhase.DEFI;
        message = "Retournez les tuiles";
    }

    private List<String> pilesRetournables() {
        if (phase != GamePhase.DEFI || encherisseur == null) return List.of();
        if (joueur(encherisseur).posees > 0) return List.of(encherisseur);
        return joueurs.entrySet().stream().filter(e -> e.getValue().posees > 0).map(Map.Entry::getKey).toList();
    }

    public synchronized void revelation(String proprietaire, int idTuile) {
        verifier(phase == GamePhase.DEFI, "Révélation reçue hors défi.");
        Tile tuile = type(idTuile);
        List<String> cibles = pilesRetournables();
        // L'ancien DTO ne donne pas le propriétaire. On ne déduit la cible que si elle est certaine.
        if (proprietaire == null && cibles.size() == 1) proprietaire = cibles.getFirst();
        verifier(proprietaire != null && cibles.contains(proprietaire),
                "Propriétaire de la tuile révélée manquant ou incohérent.");
        joueur(proprietaire).posees--;
        revelees.add(tuile);
    }

    public synchronized void finManche(String challenger, boolean gagne, Integer idPerdue) {
        Participant participant = joueur(challenger);
        verifier(phase == GamePhase.DEFI && challenger.equals(encherisseur), "Résultat de manche inattendu.");
        if (gagne) {
            participant.defis++;
            message = challenger + " réussit son défi !";
        } else {
            verifier(participant.restantes > 0, "Perte de tuile incohérente.");
            if (moi.equals(challenger)) {
                verifier(idPerdue != null && tuilesPossedees.remove(idPerdue), "Identifiant de la tuile perdue absent ou invalide.");
                tuilePerdue = type(idPerdue);
            }
            participant.restantes--;
            message = challenger + " perd une tuile" + (tuilePerdue == null ? "." : " (" + (tuilePerdue == Tile.CRANE ? "crâne" : "fleur") + ").");
        }
        resultatPrecedent = message;
        phase = GamePhase.RESULTAT_MANCHE;
        tour = "";
    }

    public synchronized void finPartie(String pseudo, Integer points, Integer monnaie) {
        joueur(pseudo);
        gagnant = pseudo;
        // Les gains indiqués par le serveur correspondent au vainqueur.
        pointsGagnes = moi.equals(pseudo) ? points : Integer.valueOf(0);
        monnaieGagnee = moi.equals(pseudo) ? monnaie : Integer.valueOf(0);
        tour = "";
        phase = GamePhase.TERMINE;
        message = pseudo + " remporte la partie.";
    }

    public synchronized void depart(String pseudo) {
        joueur(pseudo);
        message = pseudo + " a quitté la partie.";
    }

    // Sélectionne une véritable tuile de la main personnelle ; les trois fleurs ont des ID distincts.
    public synchronized int idTuile(Tile tuile) {
        return main.stream().filter(id -> type(id) == tuile).findFirst()
                .orElseThrow(() -> new IllegalStateException("Tuile indisponible."));
    }

    public synchronized Integer pointsGagnes() {
        return pointsGagnes;
    }

    public synchronized Integer monnaieGagnee() {
        return monnaieGagnee;
    }

    public synchronized GameState etat() {
        return new GameState(id, manche, phase, tour, encherisseur, enchere,
                joueurs.entrySet().stream().map(e -> new GameState.Player(e.getKey(),
                        e.getValue().restantes, e.getValue().defis, e.getValue().posees, e.getValue().passe)).toList(),
                main.stream().map(ApiGameProjection::type).toList(), List.copyOf(revelees),
                pilesRetournables(), message, gagnant, tuilePerdue);
    }
}
