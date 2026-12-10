package Services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import Models.ActionIA;
import Models.DecisionIA;
import Models.EtatIA;

// Tests de IAService : on impose le tirage au hasard pour tester chaque branche du pseudo-code
class IAServiceTest {

    // IA dont le tirage est imposé : le "pourcentage" tiré vaut toujours la valeur donnée (entre 1 et 100)
    private IAService iaAvecTirage(int pourcentage) {
        return new IAService(borne -> pourcentage - 1);
    }

    // État sans enchère en cours
    private EtatIA sansEnchere(boolean peutPoser, int tuilesPosees) {
        return new EtatIA(false, peutPoser, tuilesPosees, 0, true);
    }

    // État avec une enchère en cours
    private EtatIA avecEnchere(int enchere, int tuilesPosees, boolean queDesFleurs) {
        return new EtatIA(true, true, tuilesPosees, enchere, queDesFleurs);
    }

    // Sans enchère, tirage 80 (limite incluse) : l'IA pose une tuile
    @Test
    void sansEnchere_tirage80_poseUneTuile() {
        DecisionIA decision = iaAvecTirage(80).decider(sansEnchere(true, 5));

        assertEquals(ActionIA.POSER_TUILE, decision.getAction());
        assertNull(decision.getValeur());
    }

    // Sans enchère, tirage 1 : l'IA pose une tuile
    @Test
    void sansEnchere_tirage1_poseUneTuile() {
        assertEquals(ActionIA.POSER_TUILE, iaAvecTirage(1).decider(sansEnchere(true, 5)).getAction());
    }

    // Sans enchère, tirage 81 : l'IA lance une enchère égale au nombre de tuiles posées
    @Test
    void sansEnchere_tirage81_lanceUneEnchere() {
        DecisionIA decision = iaAvecTirage(81).decider(sansEnchere(true, 5));

        assertEquals(ActionIA.ENCHERIR, decision.getAction());
        assertEquals(5, decision.getValeur());
    }

    // Sans enchère et sans tuile à poser : l'IA enchérit à coup sûr, même avec un tirage bas
    @Test
    void sansEnchere_plusDeTuile_encheritToujours() {
        DecisionIA decision = iaAvecTirage(1).decider(sansEnchere(false, 4));

        assertEquals(ActionIA.ENCHERIR, decision.getAction());
        assertEquals(4, decision.getValeur());
    }

    // Enchère en cours, que des fleurs, tirage 70 (limite incluse) : surenchère de 1
    @Test
    void avecEnchere_queDesFleurs_tirage70_surencherit() {
        DecisionIA decision = iaAvecTirage(70).decider(avecEnchere(2, 6, true));

        assertEquals(ActionIA.SURENCHERIR, decision.getAction());
        assertEquals(3, decision.getValeur());
    }

    // Enchère en cours, que des fleurs, tirage 71 : l'IA se retire
    @Test
    void avecEnchere_queDesFleurs_tirage71_seRetire() {
        DecisionIA decision = iaAvecTirage(71).decider(avecEnchere(2, 6, true));

        assertEquals(ActionIA.SE_RETIRER, decision.getAction());
        assertNull(decision.getValeur());
    }

    // Enchère en cours, au moins un crâne, tirage 20 (limite incluse) : surenchère de 1
    @Test
    void avecEnchere_unCrane_tirage20_surencherit() {
        DecisionIA decision = iaAvecTirage(20).decider(avecEnchere(2, 6, false));

        assertEquals(ActionIA.SURENCHERIR, decision.getAction());
        assertEquals(3, decision.getValeur());
    }

    // Enchère en cours, au moins un crâne, tirage 21 : l'IA se retire
    @Test
    void avecEnchere_unCrane_tirage21_seRetire() {
        assertEquals(ActionIA.SE_RETIRER, iaAvecTirage(21).decider(avecEnchere(2, 6, false)).getAction());
    }

    // L'enchère a déjà atteint le nombre de tuiles posées : l'IA se retire, même avec un tirage très bas
    @Test
    void avecEnchere_plafondAtteint_seRetire() {
        assertEquals(ActionIA.SE_RETIRER, iaAvecTirage(1).decider(avecEnchere(6, 6, true)).getAction());
    }

    // Juste sous le plafond : l'IA peut surenchérir jusqu'au nombre de tuiles posées
    @Test
    void avecEnchere_justeSousLePlafond_surencheritJusquAuPlafond() {
        DecisionIA decision = iaAvecTirage(1).decider(avecEnchere(5, 6, true));

        assertEquals(ActionIA.SURENCHERIR, decision.getAction());
        assertEquals(6, decision.getValeur());
    }

    // L'indice de la tuile à poser reste dans la main (tirage maximal : dernière tuile)
    @Test
    void choisirIndexTuile_resteDansLaMain() {
        IAService ia = new IAService(borne -> borne - 1);

        assertEquals(2, ia.choisirIndexTuile(3));
    }

    // Une main vide est refusée
    @Test
    void choisirIndexTuile_mainVide_lanceUneErreur() {
        assertThrows(IllegalArgumentException.class, () -> iaAvecTirage(1).choisirIndexTuile(0));
    }
}