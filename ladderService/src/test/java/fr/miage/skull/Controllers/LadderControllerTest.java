package fr.miage.skull.Controllers;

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

import fr.miage.skull.GlobalExceptionHandler;
import fr.miage.skull.DTOs.HistoriqueResponseDTO;
import fr.miage.skull.Models.ScoreData;
import fr.miage.skull.mappers.LadderMapper;
import fr.miage.skull.services.LadderService;

// Tests de LadderController : on isole le controller, on mocke le service,
// on simule des requêtes HTTP et on vérifie les codes de retour et le JSON
@ExtendWith(MockitoExtension.class)
class LadderControllerTest {

    @Mock
    private LadderService service;
    private MockMvc mockMvc;

    // Avant chaque test : on branche le controller, son mapper et le GlobalExceptionHandler
    @BeforeEach
    void preparer() {
        LadderController controller = new LadderController(service, new LadderMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                // l'historique lit le membre connecté avec @AuthenticationPrincipal : résolveur de Spring Security
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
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

    // GET /api/membres/me/historique : 200, et l'historique demandé est celui du membre connecté
    @Test
    void historique_renvoie200PourLeMembreConnecte() throws Exception {
        connecter("marie");
        when(service.consulterHistorique("marie")).thenReturn(new HistoriqueResponseDTO(List.of()));

        mockMvc.perform(get("/api/membres/me/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parties").isEmpty());

        verify(service).consulterHistorique("marie");
    }

    // GET /api/membres/scores : 200 avec un objet {"scores": [...]} (pseudo, points, victoires)
    @Test
    void scores_renvoie200AvecLeClassement() throws Exception {
        when(service.consulterScores()).thenReturn(List.of(
                new ScoreData("jean123", 250, 3),
                new ScoreData("lea", 100, 0)));

        mockMvc.perform(get("/api/membres/scores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scores.length()").value(2))
                .andExpect(jsonPath("$.scores[0].pseudo").value("jean123"))
                .andExpect(jsonPath("$.scores[0].points").value(250))
                .andExpect(jsonPath("$.scores[0].nbVictoires").value(3))
                .andExpect(jsonPath("$.scores[1].pseudo").value("lea"));
    }

    // GET /api/membres/scores sans membre : 200 avec une liste vide
    @Test
    void scores_aucunMembre_renvoie200ListeVide() throws Exception {
        when(service.consulterScores()).thenReturn(List.of());

        mockMvc.perform(get("/api/membres/scores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scores").isEmpty());
    }
}