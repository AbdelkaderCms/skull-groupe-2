package Models;

// Ce que l'IA a besoin de savoir pour décider (construit par GameService à partir de la manche)
public class EtatIA {
    private final boolean enchereEnCours;     // y a-t-il déjà une enchère dans cette manche ?
    private final boolean peutPoserTuile;     // l'IA a-t-elle encore une tuile à poser ?
    private final int nombreTuilesPosees;     // nombre total de tuiles posées sur la table 
    private final int enchereActuelle;        // valeur de l'enchère courante (0 s'il n'y en a pas)
    private final boolean aPoseQueDesFleurs;  // l'IA n'a posé que des fleurs (aucun crâne) ?

    public EtatIA(boolean enchereEnCours, boolean peutPoserTuile, int nombreTuilesPosees,
                  int enchereActuelle, boolean aPoseQueDesFleurs) {
        this.enchereEnCours = enchereEnCours;
        this.peutPoserTuile = peutPoserTuile;
        this.nombreTuilesPosees = nombreTuilesPosees;
        this.enchereActuelle = enchereActuelle;
        this.aPoseQueDesFleurs = aPoseQueDesFleurs;
    }

    public boolean isEnchereEnCours() { return enchereEnCours; }
    public boolean isPeutPoserTuile() { return peutPoserTuile; }
    public int getNombreTuilesPosees() { return nombreTuilesPosees; }
    public int getEnchereActuelle() { return enchereActuelle; }
    public boolean isAPoseQueDesFleurs() { return aPoseQueDesFleurs; }
}