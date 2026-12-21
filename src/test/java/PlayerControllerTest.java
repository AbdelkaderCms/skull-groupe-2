import skull.GlobalExceptionHandler;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import skull.GlobalExceptionHandler;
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
    private PlayerService service; 
    private MockMvc mockMvc; 

    private static final String CORPS_SIGNALEMENT =
            "{\"idJoueurSignale\":7,\"motif\":\"Suspicion de triche\",\"description\":\"Il connaissait mes tuiles\"}";

    // Avant chaque test : on branche le controller, son mapper et le GlobalExceptionHandler (pour tester les codes d'erreur)
    @BeforeEach
    void preparer() {
        PlayerController controller = new PlayerController(service, new SignalementMapper(), new MembreMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                // /api/membres/me lit le membre connecté avec @AuthenticationPrincipal : on ajoute le résolveur de Spring Security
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

    // GET /api/membres/me : 200 avec les informations du membre connecté
    @Test
    void consulterJoueur_membreConnecte_renvoie200() throws Exception {
        // Préparation : le service retourne le membre jean123
        MembreEntity membre = new MembreEntity();
        membre.setId(3L);
        membre.setPseudo("jean123");
        membre.setPoints(250);
        membre.setMonnaie(40);
        membre.setEstBanni(false);
        when(service.consulterJoueur("jean123")).thenReturn(membre);

        // Exécution et vérification
        mockMvc.perform(get("/api/membres/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.pseudo").value("jean123"))
                .andExpect(jsonPath("$.points").value(250))
                .andExpect(jsonPath("$.monnaie").value(40))
                .andExpect(jsonPath("$.estBanni").value(false));
    }

    // GET /api/membres/me quand le membre n'existe plus en base : 404
    @Test
    void consulterJoueur_membreInconnu_renvoie404() throws Exception {
        when(service.consulterJoueur("jean123")).thenThrow(new NotFoundException("Le membre n'existe pas"));

        mockMvc.perform(get("/api/membres/me"))
                .andExpect(status().isNotFound());
    }

    // POST /api/signalements valide : 201 avec l'identifiant du signalement créé
    @Test
    void signaler_valide_renvoie201() throws Exception {
        // Préparation : le service retourne un signalement dont l'id vaut 5
        SignalementEntity signalement = new SignalementEntity();
        ReflectionTestUtils.setField(signalement, "id", 5); // l'id est normalement généré par la base
        when(service.signalerJoueur(any(SignalerJoueurDTO.class))).thenReturn(signalement);

        // Exécution et vérification
        mockMvc.perform(post("/api/signalements").contentType(MediaType.APPLICATION_JSON).content(CORPS_SIGNALEMENT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.signalementId").value(5));
    }

    // POST /api/signalements avec des champs invalides : 400
    @Test
    void signaler_champsInvalides_renvoie400() throws Exception {
        when(service.signalerJoueur(any(SignalerJoueurDTO.class))).thenThrow(new InvalidPayloadException("Champs invalides"));

        mockMvc.perform(post("/api/signalements").contentType(MediaType.APPLICATION_JSON).content(CORPS_SIGNALEMENT))
                .andExpect(status().isBadRequest());
    }

    // POST /api/signalements avec un joueur signalé inexistant : 404
    @Test
    void signaler_joueurInconnu_renvoie404() throws Exception {
        when(service.signalerJoueur(any(SignalerJoueurDTO.class))).thenThrow(new NotFoundException("Joueur signalé introuvable"));

        mockMvc.perform(post("/api/signalements").contentType(MediaType.APPLICATION_JSON).content(CORPS_SIGNALEMENT))
                .andExpect(status().isNotFound());
    }

        // GET /api/signalements : 200 avec l'identifiant du signalement, celui du membre signalé et le motif
    @Test
    void consulter_renvoie200AvecMembreEtMessage() throws Exception {
        MembreEntity membre = new MembreEntity();
        membre.setId(7L);
        SignalementEntity signalement = new SignalementEntity();
        ReflectionTestUtils.setField(signalement, "id", 3); // pas de setter pour l'id : on le fixe directement
        signalement.setMotif("Suspicion de triche");
        signalement.setMembreEntity(membre);
        when(service.consulterSignalements()).thenReturn(List.of(signalement));

        mockMvc.perform(get("/api/signalements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].idMembre").value(7))
                .andExpect(jsonPath("$[0].message").value("Suspicion de triche"));
    }

    // GET /api/signalements sans signalement : 200 avec une liste vide
    @Test
    void consulter_aucunSignalement_renvoie200ListeVide() throws Exception {
        when(service.consulterSignalements()).thenReturn(List.of());

        mockMvc.perform(get("/api/signalements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // PATCH /api/membres/7/banni avec {"EstBanni": true} : 204
    @Test
    void bannir_valide_renvoie204() throws Exception {
        mockMvc.perform(patch("/api/membres/7/banni").contentType(MediaType.APPLICATION_JSON).content("{\"EstBanni\": true}"))
                .andExpect(status().isNoContent());

        verify(service).bannirMembre(eq(7L), any(BannirMembreDTO.class)); // le service a bien été appelé avec l'id 7
    }

    // PATCH /api/membres/9/banni sur un membre inexistant : 404
    @Test
    void bannir_membreInconnu_renvoie404() throws Exception {
        doThrow(new NotFoundException("Membre inexistant")).when(service).bannirMembre(eq(9L), any(BannirMembreDTO.class));

        mockMvc.perform(patch("/api/membres/9/banni").contentType(MediaType.APPLICATION_JSON).content("{\"EstBanni\": true}"))
                .andExpect(status().isNotFound());
    }

    // PATCH /api/membres/7/banni avec une requête invalide : 400
    @Test
    void bannir_requeteInvalide_renvoie400() throws Exception {
        doThrow(new InvalidPayloadException("Requete invalide")).when(service).bannirMembre(eq(7L), any(BannirMembreDTO.class));

        mockMvc.perform(patch("/api/membres/7/banni").contentType(MediaType.APPLICATION_JSON).content("{\"EstBanni\": false}"))
                .andExpect(status().isBadRequest());
    }



    // DELETE /api/signalements/3 : 204, et le service a bien rejeté le signalement 3
    @Test
    void rejeter_valide_renvoie204() throws Exception {
        mockMvc.perform(delete("/api/signalements/3"))
                .andExpect(status().isNoContent());

        verify(service).rejeterSignalement(3);
    }

    // DELETE /api/signalements/99 sur un signalement inexistant : 404
    @Test
    void rejeter_signalementInconnu_renvoie404() throws Exception {
        doThrow(new NotFoundException("Signalement inexistant")).when(service).rejeterSignalement(99);

        mockMvc.perform(delete("/api/signalements/99"))
                .andExpect(status().isNotFound());
    }
}