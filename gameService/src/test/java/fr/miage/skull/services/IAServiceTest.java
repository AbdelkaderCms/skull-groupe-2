package fr.miage.skull.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.miage.skull.Models.ActionIA;
import fr.miage.skull.Models.DecisionIA;
import fr.miage.skull.Models.EtatIA;

// Tests de IAService : on impose le tirage au hasard pour tester chaque branche de la décision de l'IA
class IAServiceTest {

    // IA dont le tirage est imposé : le "pourcentage" tiré vaut toujours la valeur donnée (entre 1 et 100).
    // Quand l'IA tire un indice dans une liste (tuile, joueur), on prend le dernier indice possible
    // si la valeur est trop grande (Math.min), pour ne jamais sortir de la liste.
    private IAService iaAvecTirage(int pourcentage) {
        return new IAService(borne -> Math.min(pourcentage - 1, borne - 1));
    }

    // État sans enchère en cours (pas le premier tour) : si peutPoser, l'IA a les tuiles 0, 1, 2, 3 en main
    private EtatIA sansEnchere(boolean peutPoser, int tuilesPosees) {
        List<Integer> tuiles = peutPoser ? List.of(0, 1, 2, 3) : List.of();
        return new EtatIA("ia", false, tuiles, tuilesPosees, 0, true, false, List.of(), false);
    }

    // État avec une enchère en cours (pas le premier tour)
    private EtatIA avecEnchere(int enchere, int tuilesPosees, boolean queDesFleurs) {
        return new EtatIA("ia", true, List.of(0, 1), tuilesPosees, enchere, queDesFleurs, false, List.of(), false);
    }

    // ---------- Premier tour ----------

    // Au premier tour, l'IA pose toujours une tuile : ici le tirage 1 choisit la première tuile de sa main
    @Test
    void premierTour_poseUneTuile() {
        EtatIA etat = new EtatIA("ia", false, List.of(0, 1, 2, 3), 0, 0, true, false, List.of(), true);

        DecisionIA decision = iaAvecTirage(1).decider(etat);

        assertEquals(ActionIA.POSER_TUILE, decision.getAction());
        assertEquals(0, decision.getValeur());
    }

    // ---------- Aucune enchère en cours ----------

    // Sans enchère, tirage 80 (limite incluse) : l'IA pose une tuile (ici la dernière de sa main)
    @Test
    void sansEnchere_tirage80_poseUneTuile() {
        DecisionIA decision = iaAvecTirage(80).decider(sansEnchere(true, 5));

        assertEquals(ActionIA.POSER_TUILE, decision.getAction());
        assertEquals(3, decision.getValeur());
    }

    // Sans enchère, tirage 1 : l'IA pose une tuile (ici la première de sa main)
    @Test
    void sansEnchere_tirage1_poseUneTuile() {
        DecisionIA decision = iaAvecTirage(1).decider(sansEnchere(true, 5));

        assertEquals(ActionIA.POSER_TUILE, decision.getAction());
        assertEquals(0, decision.getValeur());
    }

    // Sans enchère, tirage 81 : l'IA lance une enchère tirée au hasard entre 1 et le nombre de tuiles posées
    // (avec le tirage maximal, on obtient la plus grande valeur possible : le nombre de tuiles posées)
    @Test
    void sansEnchere_tirage81_lanceUneEnchere() {
        DecisionIA decision = iaAvecTirage(81).decider(sansEnchere(true, 5));

        assertEquals(ActionIA.ENCHERIR, decision.getAction());
        assertEquals(5, decision.getValeur());
    }

    // Sans enchère et sans tuile à poser : l'IA enchérit à coup sûr, même avec un tirage bas,
    // avec une valeur tirée entre 1 et le nombre de tuiles posées
    @Test
    void sansEnchere_plusDeTuile_encheritToujours() {
        DecisionIA decision = iaAvecTirage(1).decider(sansEnchere(false, 4));

        assertEquals(ActionIA.ENCHERIR, decision.getAction());
        assertTrue(decision.getValeur() >= 1 && decision.getValeur() <= 4);
    }

    // ---------- Enchère en cours ----------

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

    // ---------- Phase de révélation ----------

    // En révélation, si l'IA fait partie des joueurs à révéler, elle commence par ses propres tuiles
    @Test
    void revelation_commenceParSesPropresTuiles() {
        EtatIA etat = new EtatIA("ia", true, List.of(0, 1), 6, 3, true, true, List.of("bob", "ia"), false);

        DecisionIA decision = iaAvecTirage(1).decider(etat);

        assertEquals(ActionIA.REVELATION, decision.getAction());
        assertEquals("ia", decision.getPseudoAReveler());
    }

    // En révélation, sans tuile à elle à révéler, l'IA choisit un autre joueur (tirage 1 : le premier de la liste)
    @Test
    void revelation_sansSesTuiles_choisitUnAutreJoueur() {
        EtatIA etat = new EtatIA("ia", true, List.of(0, 1), 6, 3, true, true, List.of("bob", "alice"), false);

        DecisionIA decision = iaAvecTirage(1).decider(etat);

        assertEquals(ActionIA.REVELATION, decision.getAction());
        assertEquals("bob", decision.getPseudoAReveler());
    }

    // Même situation avec le tirage maximal : l'IA choisit le dernier joueur de la liste
    @Test
    void revelation_tirageMaximal_choisitLeDernierJoueur() {
        EtatIA etat = new EtatIA("ia", true, List.of(0, 1), 6, 3, true, true, List.of("bob", "alice"), false);

        DecisionIA decision = iaAvecTirage(100).decider(etat);

        assertEquals("alice", decision.getPseudoAReveler());
    }

    // ---------- Choix de l'indice d'une tuile ----------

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