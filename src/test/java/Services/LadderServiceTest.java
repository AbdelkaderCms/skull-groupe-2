package Services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import skull.Entities.MembreEntity;
import skull.Entities.PartieEntity;
import skull.Models.ScoreData;
import skull.Repositories.MembreRepository;
import skull.Repositories.PartieRepository;
import skull.Services.LadderService;

// Tests de LadderService : les repositories sont des mocks, pas de vraie base
@ExtendWith(MockitoExtension.class)
class LadderServiceTest {

    @Mock
    private PartieRepository partieRepo; 

    @Mock
    private MembreRepository membreRepo; 

    @InjectMocks
    private LadderService service;

    // Teste que l'historique retourne les parties trouvées pour le pseudo
    @Test
    void consulterHistorique_retourneLesPartiesDuJoueur() {
        when(partieRepo.findTop5ByJoueurs_PseudoAndGagnantEntityIsNotNullOrderByDateDesc("jean123")).thenReturn(List.of(new PartieEntity(4, 1)));

        assertEquals(1, service.consulterHistorique("jean123").size());
        verify(partieRepo).findTop5ByJoueurs_PseudoAndGagnantEntityIsNotNullOrderByDateDesc("jean123");
    }

    // Teste qu'un joueur sans partie obtient une liste vide
    @Test
    void consulterHistorique_aucunePartie_retourneListeVide() {
        when(partieRepo.findTop5ByJoueurs_PseudoAndGagnantEntityIsNotNullOrderByDateDesc("bob")).thenReturn(List.of());

        assertTrue(service.consulterHistorique("bob").isEmpty());
    }

    // Teste que les scores sont classés comme dans le repository et complétés par le nombre de victoires
    @Test
    void consulterScores_ajouteLeNombreDeVictoires() {
        MembreEntity alice = new MembreEntity();
        alice.setPseudo("alice");
        alice.setPoints(300);
        MembreEntity bob = new MembreEntity();
        bob.setPseudo("bob");
        bob.setPoints(100);
        when(membreRepo.findAllByOrderByPointsDesc()).thenReturn(List.of(alice, bob));
        when(partieRepo.countByGagnantEntity_Pseudo("alice")).thenReturn(3L);
        when(partieRepo.countByGagnantEntity_Pseudo("bob")).thenReturn(0L);

        List<ScoreData> resultat = service.consulterScores();

        assertEquals(2, resultat.size());
        assertEquals("alice", resultat.get(0).getPseudo());
        assertEquals(300, resultat.get(0).getPoints());
        assertEquals(3L, resultat.get(0).getNbVictoires());
        assertEquals("bob", resultat.get(1).getPseudo());
        assertEquals(0L, resultat.get(1).getNbVictoires());
    }
}