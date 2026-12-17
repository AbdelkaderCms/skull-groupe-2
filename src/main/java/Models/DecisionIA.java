package Models;

// La réponse de l'IA : une action et, pour une enchère, sa valeur
public class DecisionIA {
    private final ActionIA action;
    private final Integer valeur; // valeur de l'enchère, null pour poser une tuile ou se retirer

    private DecisionIA(ActionIA action, Integer valeur) {
        this.action = action;
        this.valeur = valeur;
    }

    public static DecisionIA poserTuile() { return new DecisionIA(ActionIA.POSER_TUILE, null); }
    public static DecisionIA encherir(int valeur) { return new DecisionIA(ActionIA.ENCHERIR, valeur); }
    public static DecisionIA surencherir(int valeur) { return new DecisionIA(ActionIA.SURENCHERIR, valeur); }
    public static DecisionIA seRetirer() { return new DecisionIA(ActionIA.SE_RETIRER, null); }

    public ActionIA getAction() { return action; }
    public Integer getValeur() { return valeur; }
}