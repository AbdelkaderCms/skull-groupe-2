package fr.miage.skull.Models;

// La réponse de l'IA : une action et, pour une enchère, sa valeur
public class DecisionIA {
    private final ActionIA action;
    private final Integer valeur; // valeur de l'enchère, null pour poser une tuile ou se retirer
    private final String pseudoAReveler;

    private DecisionIA(ActionIA action, Integer valeur, String pseudo) {
        this.action = action;
        this.valeur = valeur;
        this.pseudoAReveler = pseudo;
    }

    public static DecisionIA poserTuile(int valeur) { return new DecisionIA(ActionIA.POSER_TUILE, valeur, null); }
    public static DecisionIA encherir(int valeur) { return new DecisionIA(ActionIA.ENCHERIR, valeur, null); }
    public static DecisionIA surencherir(int valeur) { return new DecisionIA(ActionIA.SURENCHERIR, valeur, null); }
    public static DecisionIA seRetirer() { return new DecisionIA(ActionIA.SE_RETIRER, null, null); }
    public static DecisionIA reveler(String pseudo) { return new DecisionIA(ActionIA.REVELATION, null, pseudo);}

    public ActionIA getAction() { return action; }
    public Integer getValeur() { return valeur; }

    public String getPseudoAReveler() {
        return pseudoAReveler;
    }
}