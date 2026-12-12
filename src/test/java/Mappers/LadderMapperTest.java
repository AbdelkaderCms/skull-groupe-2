package Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import skull.DTOs.HistoriquePartieDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.MancheEntity;
import skull.Entities.PartieEntity;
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

    // Fabrique une manche avec son challenger et son résultat
    private MancheEntity manche(JoueurEntity challenger, boolean gagnee) {
        MancheEntity manche = new MancheEntity();
        manche.setEstGagnee(gagnee);
        ReflectionTestUtils.setField(manche, "joueurEntity", challenger);
        return manche;
    }

    // Teste que le mapper donne le gagnant, la liste triée des joueurs et les défis gagnés par le joueur courant
    @Test
    void toHistoriqueDto_compteLesDefisGagnesDuJoueurCourant() {
        JoueurEntity alice = joueur("alice");
        JoueurEntity bob = joueur("bob");
        PartieEntity partie = new PartieEntity(2, 0);
        ReflectionTestUtils.setField(partie, "joueurs", Set.of(bob, alice));
        ReflectionTestUtils.setField(partie, "gagnantEntity", alice);
        ReflectionTestUtils.setField(partie, "mancheEntities",
                Set.of(manche(alice, true), manche(alice, true), manche(bob, true), manche(alice, false)));

        HistoriquePartieDTO dto = mapper.toHistoriqueDto(partie, "alice");

        assertEquals("alice", dto.getPseudoGagnant());
        assertEquals(List.of("alice", "bob"), dto.getPseudoJoueurs());
        assertEquals(2, dto.getNbDefisGagnes()); // 2 défis gagnés par alice (un perdu, un gagné par bob)
    }

    // Teste que le même historique donne un autre résultat pour un autre joueur courant
    @Test
    void toHistoriqueDto_defisGagnesDependentDuJoueurCourant() {
        JoueurEntity alice = joueur("alice");
        JoueurEntity bob = joueur("bob");
        PartieEntity partie = new PartieEntity(2, 0);
        ReflectionTestUtils.setField(partie, "joueurs", Set.of(alice, bob));
        ReflectionTestUtils.setField(partie, "mancheEntities", Set.of(manche(alice, true), manche(bob, true)));

        assertEquals(1, mapper.toHistoriqueDto(partie, "bob").getNbDefisGagnes());
    }

    // Teste qu'une partie en cours (sans gagnant, sans manche) ne fait pas planter le mapper
    @Test
    void toHistoriqueDto_partieEnCours_pasDeGagnantNiDeDefis() {
        PartieEntity partie = new PartieEntity(3, 1);

        HistoriquePartieDTO dto = mapper.toHistoriqueDto(partie, "alice");

        assertNull(dto.getPseudoGagnant());
        assertEquals(0, dto.getNbDefisGagnes());
        assertEquals(List.of(), dto.getPseudoJoueurs());
    }
}