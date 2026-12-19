package Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import skull.DTOs.HistoriquePartieDTO;
import skull.DTOs.JoueurResponseDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.MancheEntity;
import skull.Entities.MembreEntity;
import skull.Entities.PartieEntity;
import skull.Entities.EnchereEntity;
import skull.Entities.TuileEntity;
import skull.Entities.TypeTuile;
import skull.Mappers.LadderMapper;

// Tests de LadderMapper : vérifient la liste des joueurs et le nombre de défis gagnés 
class LadderMapperTest {

    private final LadderMapper mapper = new LadderMapper();

    // Fabrique un joueur avec son pseudo
    private JoueurEntity joueur(String pseudo) {
        JoueurEntity joueur = new JoueurEntity();
        joueur.setPseudo(pseudo);
        return joueur;
    }

    // Fabrique un membre inscrit (un MembreEntity est un joueur, mais pas une IA)
    private MembreEntity membre(String pseudo, Long id) {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo(pseudo);
        membre.setId(id);
        return membre;
    }

    // Fabrique une manche terminée avec son challenger et son résultat
    // Une manche terminée contient toujours une enchère, et une tuile (celle qui a été révélée) :
    // le mapper lit ces deux informations pour construire le détail des manches.
    private MancheEntity manche(JoueurEntity challenger, boolean gagnee) {
        MancheEntity manche = new MancheEntity();
        manche.setEstGagnee(gagnee);
        ReflectionTestUtils.setField(manche, "joueurEntity", challenger);
        ReflectionTestUtils.setField(manche, "coupEntities", List.of(new EnchereEntity(2)));
        TuileEntity tuile = new TuileEntity();
        tuile.setType(TypeTuile.CRANE);
        manche.setTuileEntity(tuile);
        return manche;
    }

    // Teste que le mapper donne le gagnant, la liste des joueurs (id, pseudo, estMembre) et les défis gagnés par le joueur courant
    @Test
    void toHistoriqueDto_compteLesDefisGagnesDuJoueurCourant() {
        MembreEntity alice = membre("alice", 1L); // un membre inscrit
        JoueurEntity ia = joueur("AliceIA"); // une IA : c'est un joueur, mais pas un membre
        ia.setId(2L);
        PartieEntity partie = new PartieEntity(1, 1);
        // Les champs joueurs et mancheEntities de PartieEntity sont des listes : on leur donne donc des List
        ReflectionTestUtils.setField(partie, "joueurs", List.of(alice, ia));
        ReflectionTestUtils.setField(partie, "gagnantEntity", alice);
        ReflectionTestUtils.setField(partie, "mancheEntities",
                List.of(manche(alice, true), manche(alice, true), manche(ia, true), manche(alice, false)));

        HistoriquePartieDTO dto = mapper.toHistoriqueDto(partie, "alice");

        assertEquals("alice", dto.getPseudoGagnant());
        assertEquals(2, dto.getJoueurs().size());
        JoueurResponseDTO premier = dto.getJoueurs().get(0);
        assertEquals(1L, premier.getId());
        assertEquals("alice", premier.getPseudo());
        assertTrue(premier.getEstMembre()); // alice est un membre
        JoueurResponseDTO second = dto.getJoueurs().get(1);
        assertEquals(2L, second.getId());
        assertEquals("AliceIA", second.getPseudo());
        assertFalse(second.getEstMembre()); // l'IA n'est pas un membre
        assertEquals(2, dto.getNbDefisGagnes()); // 2 défis gagnés par alice (un perdu, un gagné par l'IA)
    }

    // Teste que le même historique donne un autre résultat pour un autre joueur courant
    @Test
    void toHistoriqueDto_defisGagnesDependentDuJoueurCourant() {
        JoueurEntity alice = joueur("alice");
        JoueurEntity bob = joueur("bob");
        PartieEntity partie = new PartieEntity(2, 0);
        ReflectionTestUtils.setField(partie, "joueurs", List.of(alice, bob));
        ReflectionTestUtils.setField(partie, "mancheEntities", List.of(manche(alice, true), manche(bob, true)));

        assertEquals(1, mapper.toHistoriqueDto(partie, "bob").getNbDefisGagnes());
    }

    // Teste qu'une partie en cours (sans gagnant, sans manche) ne fait pas planter le mapper
    @Test
    void toHistoriqueDto_partieEnCours_pasDeGagnantNiDeDefis() {
        PartieEntity partie = new PartieEntity(3, 1);

        HistoriquePartieDTO dto = mapper.toHistoriqueDto(partie, "alice");

        assertNull(dto.getPseudoGagnant());
        assertEquals(0, dto.getNbDefisGagnes());
        assertTrue(dto.getJoueurs().isEmpty()); // aucun joueur dans la partie
    }
}