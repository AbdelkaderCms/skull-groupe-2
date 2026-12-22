package fr.miage.skull.Controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import fr.miage.skull.GlobalExceptionHandler;
import fr.miage.skull.DTOs.AjoutSetDTO;
import fr.miage.skull.DTOs.UpdateScoreDTO;
import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.mappers.MembreMapper;
import fr.miage.skull.mappers.SignalementMapper;
import fr.miage.skull.services.PlayerService;

// Tests de PlayerController : inscription et routes "internes" appelées par les autres services
// (score, aspects, classement). On isole le controller, on mocke le service, on simule des requêtes HTTP
@ExtendWith(MockitoExtension.class)
class PlayerControllerInternesTest {

    @Mock
    private PlayerService service;
    private MockMvc mockMvc;

    private static final String CORPS_INSCRIPTION =
            "{\"pseudo\":\"jean123\",\"mail\":\"jean@mail.fr\",\"mdp\":\"Secret12!\"}";

    // Avant chaque test : on branche le controller, ses mappers et le GlobalExceptionHandler (pour tester les codes d'erreur)
    @BeforeEach
    void preparer() {
        PlayerController controller = new PlayerController(service, new SignalementMapper(), new MembreMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // Fabrique un membre pour les réponses
    private MembreEntity membre(Long id, String pseudo, int points) {
        MembreEntity membre = new MembreEntity();
        membre.setId(id);
        membre.setPseudo(pseudo);
        membre.setPoints(points);
        membre.setMonnaie(0);
        return membre;
    }

    // POST /api/membres : 201, et le service est appelé pour inscrire le membre
    @Test
    void inscription_valide_renvoie201() throws Exception {
        mockMvc.perform(post("/api/membres").contentType(MediaType.APPLICATION_JSON).content(CORPS_INSCRIPTION))
                .andExpect(status().isCreated());

        verify(service).inscription(any(MembreEntity.class));
    }

    // POST /api/membres avec un pseudo ou un email déjà utilisé : 409
    @Test
    void inscription_dejaUtilise_renvoie409() throws Exception {
        doThrow(new ConflictException("Pseudo déjà utilisé")).when(service).inscription(any(MembreEntity.class));

        mockMvc.perform(post("/api/membres").contentType(MediaType.APPLICATION_JSON).content(CORPS_INSCRIPTION))
                .andExpect(status().isConflict());
    }

    // GET /api/internal/membres/{pseudo} : 200 avec les informations du membre
    @Test
    void interne_consulterMembre_renvoie200() throws Exception {
        when(service.consulterJoueur("jean123")).thenReturn(membre(3L, "jean123", 250));

        mockMvc.perform(get("/api/internal/membres/jean123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.pseudo").value("jean123"))
                .andExpect(jsonPath("$.points").value(250));
    }

    // GET /api/internal/membres : 200 avec les membres dans l'ordre fourni par le service (classement)
    @Test
    void interne_classement_renvoie200() throws Exception {
        when(service.getMembresByPoints()).thenReturn(List.of(membre(1L, "jean123", 250), membre(2L, "lea", 100)));

        mockMvc.perform(get("/api/internal/membres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].pseudo").value("jean123"))
                .andExpect(jsonPath("$[1].pseudo").value("lea"));
    }

    // PATCH /api/internal/membres/{pseudo}/score : 204, et le service reçoit le pseudo
    @Test
    void interne_updateScore_renvoie204() throws Exception {
        mockMvc.perform(patch("/api/internal/membres/jean123/score")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"score\":10,\"monnaie\":5}"))
                .andExpect(status().isNoContent());

        verify(service).updateScore(eq("jean123"), any(UpdateScoreDTO.class));
    }

    // PATCH /api/internal/membres/{pseudo}/score sur un membre inconnu : 404
    @Test
    void interne_updateScore_membreInconnu_renvoie404() throws Exception {
        doThrow(new NotFoundException("joueur introuvable")).when(service).updateScore(eq("inconnu"), any(UpdateScoreDTO.class));

        mockMvc.perform(patch("/api/internal/membres/inconnu/score")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"score\":10,\"monnaie\":5}"))
                .andExpect(status().isNotFound());
    }

    // PATCH /api/internal/membres/{pseudo}/sets : 204, et le service ajoute l'aspect acheté
    @Test
    void interne_ajoutSet_renvoie204() throws Exception {
        mockMvc.perform(patch("/api/internal/membres/jean123/sets")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"prix\":50,\"setId\":2}"))
                .andExpect(status().isNoContent());

        verify(service).ajoutSet(eq("jean123"), any(AjoutSetDTO.class));
    }

    // PATCH /api/internal/membres/{pseudo}/set/{id} : 204, et le service change l'aspect courant
    @Test
    void interne_setSetCourant_renvoie204() throws Exception {
        mockMvc.perform(patch("/api/internal/membres/jean123/set/2"))
                .andExpect(status().isNoContent());

        verify(service).setSetCourant("jean123", 2);
    }
}