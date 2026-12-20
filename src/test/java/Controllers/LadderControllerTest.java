package Controllers;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import skull.Controllers.LadderController;
import skull.Entities.PartieEntity;
import skull.Mappers.LadderMapper;
import skull.Models.ScoreData;
import skull.Services.LadderService;

// Tests de LadderController : on isole le controller, on mocke le service,
// on simule des requêtes HTTP et on vérifie les codes de retour et le JSON du contrat API
@ExtendWith(MockitoExtension.class)
class LadderControllerTest {

    @Mock
    private LadderService service; 

    private MockMvc mockMvc; 

    // Avant chaque test : on branche le controller avec son vrai mapper.
    // Le controller lit le membre connecté avec @AuthenticationPrincipal. Dans ce test unitaire il n'y a
    // pas de vraie sécurité : on ajoute donc le résolveur de Spring Security et on "connecte" jean123 à la main.
    @BeforeEach
    void preparer() {
        LadderController controller = new LadderController(service, new LadderMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        connecter("jean123");
    }

    // Après chaque test : on déconnecte, pour ne pas gêner les autres tests
    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    // Simule un membre connecté (à la place du jeton JWT, on met l'utilisateur directement dans le contexte)
    private void connecter(String pseudo) {
        User utilisateur = new User(pseudo, "mdp", List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(utilisateur, null, utilisateur.getAuthorities()));
    }

    // GET /api/membres/me/historique avec des parties : 200 et objet {"parties": [...]}
    @Test
    void historique_avecParties_renvoie200() throws Exception {
        // Préparation : le service retourne une partie à 4 joueurs et 1 IA
        when(service.consulterHistorique("jean123")).thenReturn(List.of(new PartieEntity(4, 1)));

        // Exécution et vérification
        mockMvc.perform(get("/api/membres/me/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parties[0].nbJoueurs").value(4))
                .andExpect(jsonPath("$.parties[0].nbIA").value(1))
                .andExpect(jsonPath("$.parties[0].nbDefisGagnes").value(0));
    }

    // GET /api/membres/me/historique pour un joueur sans partie : 204
    @Test
    void historique_aucunePartie_renvoie204() throws Exception {
        connecter("bob"); // on remplace le membre connecté par bob
        when(service.consulterHistorique("bob")).thenReturn(List.of());

        mockMvc.perform(get("/api/membres/me/historique"))
                .andExpect(status().isNoContent());
    }

    // Le pseudo utilisé est celui du membre connecté 
    @Test
    void historique_utiliseLePseudoDuMembreConnecte() throws Exception {
        when(service.consulterHistorique("jean123")).thenReturn(List.of());

        mockMvc.perform(get("/api/membres/me/historique"))
                .andExpect(status().isNoContent());

        verify(service).consulterHistorique("jean123"); // le service a bien reçu le pseudo du membre connecté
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