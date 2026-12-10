package Controllers;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import Entities.PartieEntity;
import Mappers.LadderMapper;
import Models.ScoreData;
import Services.LadderService;

// Tests de LadderController : on isole le controller, on mocke le service,
// on simule des requêtes HTTP et on vérifie les codes de retour et le JSON du contrat API
@ExtendWith(MockitoExtension.class)
class LadderControllerTest {

    @Mock
    private LadderService service; 

    private MockMvc mockMvc; 

    // Avant chaque test : on branche le controller avec son vrai mapper
    @BeforeEach
    void preparer() {
        LadderController controller = new LadderController(service, new LadderMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    // GET /api/membres/me/historique?pseudo=jean123 avec des parties : 200 et objet {"parties": [...]}
    @Test
    void historique_avecParties_renvoie200() throws Exception {
        // Préparation : le service retourne une partie à 4 joueurs et 1 IA
        when(service.consulterHistorique("jean123")).thenReturn(List.of(new PartieEntity(4, 1)));

        // Exécution et vérification
        mockMvc.perform(get("/api/membres/me/historique").param("pseudo", "jean123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parties[0].nbJoueurs").value(4))
                .andExpect(jsonPath("$.parties[0].nbIA").value(1))
                .andExpect(jsonPath("$.parties[0].nbDefisGagnes").value(0));
    }

    // GET /api/membres/me/historique pour un joueur sans partie : 204
    @Test
    void historique_aucunePartie_renvoie204() throws Exception {
        when(service.consulterHistorique("bob")).thenReturn(List.of());

        mockMvc.perform(get("/api/membres/me/historique").param("pseudo", "bob"))
                .andExpect(status().isNoContent());
    }

    // GET /api/membres/me/historique sans le paramètre pseudo : 400, et le service n'est pas appelé
    @Test
    void historique_sansPseudo_renvoie400() throws Exception {
        mockMvc.perform(get("/api/membres/me/historique"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // GET /api/membres/scores : 200 et objet {"scores": [...]} avec pseudo, points, nbVictoires, dans l'ordre du service
    @Test
    void scores_renvoie200AvecLeClassement() throws Exception {
        when(service.consulterScores()).thenReturn(List.of(
                new ScoreData("alice", 300, 3L),
                new ScoreData("bob", 100, 0L)));

        mockMvc.perform(get("/api/membres/scores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scores[0].pseudo").value("alice"))
                .andExpect(jsonPath("$.scores[0].points").value(300))
                .andExpect(jsonPath("$.scores[0].nbVictoires").value(3))
                .andExpect(jsonPath("$.scores[1].pseudo").value("bob"));
    }

    // GET /api/membres/scores sans aucun membre : 200 avec une liste vide
    @Test
    void scores_aucunMembre_renvoie200ListeVide() throws Exception {
        when(service.consulterScores()).thenReturn(List.of());

        mockMvc.perform(get("/api/membres/scores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scores").isEmpty());
    }
}