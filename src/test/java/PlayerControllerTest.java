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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import skull.Controllers.PlayerController;
import skull.DTOs.BannirMembreDTO;
import skull.DTOs.SignalerJoueurDTO;
import skull.Entities.MembreEntity;
import skull.Entities.SignalementEntity;
import skull.Exceptions.InvalidPayloadException;
import skull.Exceptions.NotFoundException;
import skull.Mappers.MembreMapper;
import skull.Mappers.SignalementMapper;
import skull.Services.PlayerService;

// Tests de PlayerController : on isole le controller, on mocke le service,
// on simule des requêtes HTTP et on vérifie les codes de retour du contrat API
@ExtendWith(MockitoExtension.class)
class PlayerControllerTest {

    @Mock
    private PlayerService service; // faux service : on ne teste que le controller

    private MockMvc mockMvc; // client HTTP simulé

    private static final String CORPS_SIGNALEMENT =
            "{\"idJoueurSignale\":7,\"motif\":\"Suspicion de triche\",\"description\":\"Il connaissait mes tuiles\"}";

    // Avant chaque test : on branche le controller, son mapper et le GlobalExceptionHandler (pour tester les codes d'erreur)
    @BeforeEach
    void preparer() {
        PlayerController controller = new PlayerController(service, new SignalementMapper(), new MembreMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // POST /signalements valide : 201 avec l'identifiant du signalement créé
    @Test
    void signaler_valide_renvoie201() throws Exception {
        // Préparation : le service retourne un signalement dont l'id vaut 5
        SignalementEntity signalement = new SignalementEntity();
        ReflectionTestUtils.setField(signalement, "id", 5); // l'id est normalement généré par la base
        when(service.signalerJoueur(any(SignalerJoueurDTO.class))).thenReturn(signalement);

        // Exécution et vérification
        mockMvc.perform(post("/signalements").contentType(MediaType.APPLICATION_JSON).content(CORPS_SIGNALEMENT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.signalementId").value(5));
    }

    // POST /signalements avec des champs invalides : 400
    @Test
    void signaler_champsInvalides_renvoie400() throws Exception {
        when(service.signalerJoueur(any(SignalerJoueurDTO.class))).thenThrow(new InvalidPayloadException("Champs invalides"));

        mockMvc.perform(post("/signalements").contentType(MediaType.APPLICATION_JSON).content(CORPS_SIGNALEMENT))
                .andExpect(status().isBadRequest());
    }

    // POST /signalements avec un joueur signalé inexistant : 404
    @Test
    void signaler_joueurInconnu_renvoie404() throws Exception {
        when(service.signalerJoueur(any(SignalerJoueurDTO.class))).thenThrow(new NotFoundException("Joueur signalé introuvable"));

        mockMvc.perform(post("/signalements").contentType(MediaType.APPLICATION_JSON).content(CORPS_SIGNALEMENT))
                .andExpect(status().isNotFound());
    }

    // GET /signalements : 200 avec le pseudo du membre signalé et le motif
    @Test
    void consulter_renvoie200AvecMembreEtMessage() throws Exception {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo("jean123");
        SignalementEntity signalement = new SignalementEntity();
        signalement.setMotif("Suspicion de triche");
        signalement.setMembreEntity(membre);
        when(service.consulterSignalements()).thenReturn(List.of(signalement));

        mockMvc.perform(get("/signalements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].membre").value("jean123"))
                .andExpect(jsonPath("$[0].message").value("Suspicion de triche"));
    }

    // GET /signalements sans signalement : 200 avec une liste vide
    @Test
    void consulter_aucunSignalement_renvoie200ListeVide() throws Exception {
        when(service.consulterSignalements()).thenReturn(List.of());

        mockMvc.perform(get("/signalements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // PATCH /membres/7 avec {"EstBanni": true} (écrit comme dans le contrat) : 204
    @Test
    void bannir_valide_renvoie204() throws Exception {
        mockMvc.perform(patch("/membres/7").contentType(MediaType.APPLICATION_JSON).content("{\"EstBanni\": true}"))
                .andExpect(status().isNoContent());

        verify(service).bannirMembre(eq(7L), any(BannirMembreDTO.class)); // le service a bien été appelé avec l'id 7
    }

    // PATCH /membres/9 sur un membre inexistant : 404
    @Test
    void bannir_membreInconnu_renvoie404() throws Exception {
        doThrow(new NotFoundException("Membre inexistant")).when(service).bannirMembre(eq(9L), any(BannirMembreDTO.class));

        mockMvc.perform(patch("/membres/9").contentType(MediaType.APPLICATION_JSON).content("{\"EstBanni\": true}"))
                .andExpect(status().isNotFound());
    }

    // PATCH /membres/7 avec une requête invalide : 400
    @Test
    void bannir_requeteInvalide_renvoie400() throws Exception {
        doThrow(new InvalidPayloadException("Requete invalide")).when(service).bannirMembre(eq(7L), any(BannirMembreDTO.class));

        mockMvc.perform(patch("/membres/7").contentType(MediaType.APPLICATION_JSON).content("{\"EstBanni\": false}"))
                .andExpect(status().isBadRequest());
    }
}