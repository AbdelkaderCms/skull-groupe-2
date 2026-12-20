package skull.Services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import skull.Models.DecisionIA;
import skull.Models.EtatIA;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;

// Service de l'IA : décide de l'action d'une IA selon l'état de la manche 
@Service
public class IAService {

    // Seuils du pseudo-code, en pourcentage (tirage entre 1 et 100)
       // sans enchère : 80 % de chances de poser une tuile
       // enchère en cours, que des fleurs : 70 % de surenchérir
       // enchère en cours, au moins un crâne : 20 % de surenchérir
    private static final int SEUIL_POSE_TUILE = 80;          
    private static final int SEUIL_SURENCHERE_FLEURS = 70;   
    private static final int SEUIL_SURENCHERE_CRANE = 20;
    private static final Logger log = LoggerFactory.getLogger(IAService.class);

    // Générateur de hasard : tirage.applyAsInt(n) renvoie un entier entre 0 et n-1
    // (remplaçable dans les tests pour avoir des tirages prévisibles)
    private final IntUnaryOperator tirage;

    // Constructeur utilisé par Spring : vrai hasard
    public IAService() {
        this(borne -> ThreadLocalRandom.current().nextInt(borne));
    }

    // Constructeur pour les tests : tirage imposé
    public IAService(IntUnaryOperator tirage) {
        this.tirage = tirage;
    }

    // Décide de l'action de l'IA selon l'état de la manche
    public DecisionIA decider(EtatIA etat) {
        if (etat.isPremierTour()){
            return deciderPose(etat);
        }
        if (etat.isModeRevelation()) {
            return deciderRevelation(etat);
        }
        if (!etat.isEnchereEnCours()) {
            return deciderSansEnchere(etat);
        }
        return deciderAvecEnchere(etat);
    }

    // Choisit au hasard l'indice de la tuile à poser parmi celles de la main de l'IA
    public int choisirIndexTuile(int nbTuilesEnMain) {
        if (nbTuilesEnMain <= 0) {
            throw new IllegalArgumentException("Aucune tuile en main");
        }
        return tirage.applyAsInt(nbTuilesEnMain);
    }

    // Tirage entre 1 et 100
    private int pourcentage() {
        return tirage.applyAsInt(100) + 1;
    }

    // Aucune enchère en cours : poser une tuile (80 %) ou lancer une enchère égale au nombre de tuiles posées
    private DecisionIA deciderSansEnchere(EtatIA etat) {
        System.out.println(etat.isPeutPoserTuile());
        if (etat.isPeutPoserTuile() && pourcentage() <= SEUIL_POSE_TUILE) {
            return DecisionIA.poserTuile(etat.getTuiles().get(tirage.applyAsInt(etat.getTuiles().size())));
        }
        // sinon, ou si l'IA ne peut plus poser de tuile : enchère égale au nombre de tuiles posées
        return DecisionIA.encherir(tirage.applyAsInt(etat.getNombreTuilesPosees()));
    }

    // Enchère en cours : surenchérir de 1 ou se retirer
    private DecisionIA deciderAvecEnchere(EtatIA etat) {
        int nouvelleEnchere = etat.getEnchereActuelle() + 1;
        // ajout au pseudo-code : on ne peut pas dépasser le nombre de tuiles posées, donc on se retire
        if (nouvelleEnchere > etat.getNombreTuilesPosees()) {
            return DecisionIA.seRetirer();
        }
        // plus l'IA est "sûre" (que des fleurs), plus elle surenchérit souvent
        int seuil = etat.isAPoseQueDesFleurs() ? SEUIL_SURENCHERE_FLEURS : SEUIL_SURENCHERE_CRANE;
        if (pourcentage() <= seuil) {
            return DecisionIA.surencherir(nouvelleEnchere);
        }
        return DecisionIA.seRetirer();
    }

    private DecisionIA deciderRevelation(EtatIA etat){
        if(etat.getJoueursAReveler().contains(etat.getPseudo())) {
            return DecisionIA.reveler(etat.getPseudo());
        }
        return DecisionIA.reveler(etat.getJoueursAReveler().get(tirage.applyAsInt(etat.getJoueursAReveler().size())));
    }
    private DecisionIA deciderPose(EtatIA etat){
        return DecisionIA.poserTuile(etat.getTuiles().get(tirage.applyAsInt(etat.getTuiles().size())));
    }
}