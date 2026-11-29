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

import Entities.MembreEntity;
import Entities.PartieEntity;
import Repositories.MembreRepository;
import Repositories.PartieRepository;

// Tests de LadderService 
@ExtendWith(MockitoExtension.class)
class LadderServiceTest {

    @Mock
    private PartieRepository partieRepo; 

    @Mock
    private MembreRepository membreRepo; 

    @InjectMocks
    private LadderService service;

    // Teste que l'historique retourne les parties trouvées pour le membre
    @Test
    void consulterHistorique_retourneLesPartiesDuMembre() {
        when(partieRepo.findTop5ByJoueurs_IdOrderByDateDesc(1L)).thenReturn(List.of(new PartieEntity(4, 1)));

        assertEquals(1, service.consulterHistorique(1L).size());
        verify(partieRepo).findTop5ByJoueurs_IdOrderByDateDesc(1L);
    }

    // Teste qu'un membre sans partie obtient une liste vide
    @Test
    void consulterHistorique_aucunePartie_retourneListeVide() {
        when(partieRepo.findTop5ByJoueurs_IdOrderByDateDesc(2L)).thenReturn(List.of());

        assertTrue(service.consulterHistorique(2L).isEmpty());
    }

    // Teste que le tableau des scores utilise le classement par points du repository
    @Test
    void consulterScores_utiliseLeClassementDuRepository() {
        when(membreRepo.findAllByOrderByPointsDesc()).thenReturn(List.of(new MembreEntity(), new MembreEntity()));

        assertEquals(2, service.consulterScores().size());
        verify(membreRepo).findAllByOrderByPointsDesc();
    }
}