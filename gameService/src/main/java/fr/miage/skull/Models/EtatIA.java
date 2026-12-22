package fr.miage.skull.Models;

import java.util.List;

// Ce que l'IA a besoin de savoir pour décider (construit par GameService à partir de la manche)
public class EtatIA {
    private final String pseudo;
    private final boolean premierTour;
    private final boolean enchereEnCours;     // y a-t-il déjà une enchère dans cette manche ?
    private final List<Integer> tuiles;     // l'IA a-t-elle encore une tuile à poser ?
    private final int nombreTuilesPosees;     // nombre total de tuiles posées sur la table 
    private final int enchereActuelle;        // valeur de l'enchère courante (0 s'il n'y en a pas)
    private final boolean aPoseQueDesFleurs;  // l'IA n'a posé que des fleurs (aucun crâne) ?
    private final boolean modeRevelation;
    private final List<String> joueursAReveler;

    public EtatIA(String pseudo, boolean enchereEnCours, List<Integer> tuiles, int nombreTuilesPosees,
                  int enchereActuelle, boolean aPoseQueDesFleurs, boolean modeRevelation, List<String> joueursAReveler, boolean premierTour) {
        this.pseudo = pseudo;
        this.enchereEnCours = enchereEnCours;
        this.tuiles = tuiles;
        this.nombreTuilesPosees = nombreTuilesPosees;
        this.enchereActuelle = enchereActuelle;
        this.aPoseQueDesFleurs = aPoseQueDesFleurs;
        this.modeRevelation = modeRevelation;
        this.joueursAReveler = joueursAReveler;
        this.premierTour = premierTour;
    }

    public boolean isEnchereEnCours() { return enchereEnCours; }
    public boolean isPeutPoserTuile() { return !tuiles.isEmpty(); }
    public int getNombreTuilesPosees() { return nombreTuilesPosees; }
    public int getEnchereActuelle() { return enchereActuelle; }
    public boolean isAPoseQueDesFleurs() { return aPoseQueDesFleurs; }
    public List<Integer> getTuiles() {
        return tuiles;
    }

    public boolean isModeRevelation() {
        return modeRevelation;
    }

    public List<String> getJoueursAReveler() {
        return joueursAReveler;
    }

    public String getPseudo() {
        return pseudo;
    }

    public boolean isPremierTour() {
        return premierTour;
    }
}