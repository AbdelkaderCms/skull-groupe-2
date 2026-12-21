package skull.Controllers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import skull.GlobalExceptionHandler;
import skull.Entities.*;
import skull.Exceptions.ConflictException;
import skull.Exceptions.InvalidPayloadException;
import skull.Exceptions.NotFoundException;
import skull.Exceptions.UnauthorizedException;
import skull.Mappers.PartieResponseMapper;
import skull.Mappers.EnchereMapper;
import skull.Mappers.RevelationMapper;
import skull.Models.EtatMancheData;
import skull.Models.RevelationData;
import skull.Services.GameService;

import java.util.HashSet;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class TestIntegrationGameController {
    @Mock
    private GameService gameService;

    private MockMvc mvc;

    @BeforeEach
    public void initialisation() {
        GameController controller = new GameController(gameService, new PartieResponseMapper(), new EnchereMapper(), new RevelationMapper());
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        UserDetails jean = User.withUsername("jean").password("x").roles("MEMBRE").build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(jean, null, jean.getAuthorities()));
    }

    @AfterEach
    public void nettoyage() {
        SecurityContextHolder.clearContext();
    }

    private MembreEntity membre(Long id) {
        MembreEntity membre = new MembreEntity();
        membre.setId(id);
        return membre;
    }

    private EnchereEntity enchere(Long joueurId, int valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        enchere.setId(100);
        enchere.setJoueurEntity(membre(joueurId));
        return enchere;
    }

    private MancheEntity manche(JoueurEntity challenger) {
        MancheEntity manche = new MancheEntity();
        manche.setId(5);
        manche.setJoueurEntity(challenger);
        return manche;
    }

    private RevelationData revelation(TypeTuile type, int fleurs, String statut) {
        TuileEntity tuile = new TuileEntity();
        tuile.setId(1);
        tuile.setType(type);
        SetEntity set = new SetEntity();
        ReflectionTestUtils.setField(set, "id", 2);
        ReflectionTestUtils.setField(set, "tuileEntities", new HashSet<>(List.of(tuile)));
        MembreEntity challenger = membre(1L);
        challenger.setSetEntity(set);
        RevelationEntity revelation = new RevelationEntity(challenger, tuile, challenger);
        revelation.setId(101);
        return new RevelationData(revelation, 3, fleurs, statut);
    }

    @Test
    public void testRejoindrePartieOK() throws Exception {
        mvc.perform(patch("/api/game/parties/1/joueur"))
                .andExpect(status().isNoContent());
    }

    @Test
    public void testRejoindrePartieEnCours() throws Exception {
        doThrow(new ConflictException("Partie en cours")).when(gameService).rejoindrePartie(1L, "jean");

        mvc.perform(patch("/api/game/parties/1/joueur"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testRejoindrePartieComplete() throws Exception {
        doThrow(new ConflictException("Partie complète")).when(gameService).rejoindrePartie(1L, "jean");

        mvc.perform(patch("/api/game/parties/1/joueur"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testRejoindrePartieInexistante() throws Exception {
        doThrow(new NotFoundException("Partie inexistante")).when(gameService).rejoindrePartie(9L, "jean");

        mvc.perform(patch("/api/game/parties/9/joueur"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testRejoindrePartieJoueurInconnu() throws Exception {
        doThrow(new UnauthorizedException("Joueur inexistant")).when(gameService).rejoindrePartie(1L, "jean");

        mvc.perform(patch("/api/game/parties/1/joueur"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void testConsulterEnchereCouranteSansEnchere() throws Exception {
        when(gameService.consulterEnchereCourante(1L)).thenReturn(null);

        mvc.perform(get("/api/game/parties/1/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enchereCourante").value(nullValue()))
                .andExpect(jsonPath("$.enchereMinimale").value(1));
    }

    @Test
    public void testConsulterEnchereCouranteAvecEnchere() throws Exception {
        when(gameService.consulterEnchereCourante(1L)).thenReturn(enchere(3L, 2));

        mvc.perform(get("/api/game/parties/1/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enchereCourante.joueurId").value(3))
                .andExpect(jsonPath("$.enchereCourante.valeur").value(2))
                .andExpect(jsonPath("$.enchereMinimale").value(3));
    }

    @Test
    public void testConsulterEnchereCourantePartieNonCommencee() throws Exception {
        when(gameService.consulterEnchereCourante(1L)).thenThrow(new NotFoundException("Manche introuvable"));

        mvc.perform(get("/api/game/parties/1/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testEncherirEncheresContinuent() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenReturn(new EtatMancheData(manche(null), enchere(1L, 2)));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 1, \"valeur\": 2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mancheId").value(5))
                .andExpect(jsonPath("$.enCours").value(true))
                .andExpect(jsonPath("$.phase").value("ENCHERES"))
                .andExpect(jsonPath("$.enchereCourante.joueurId").value(1))
                .andExpect(jsonPath("$.enchereCourante.valeur").value(2))
                .andExpect(jsonPath("$.challengerId").doesNotExist());
    }

    @Test
    public void testEncherirDesigneLeChallenger() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenReturn(new EtatMancheData(manche(membre(1L)), enchere(1L, 3)));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 1, \"valeur\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("RESOLUTION"))
                .andExpect(jsonPath("$.challengerId").value(1));
    }

    @Test
    public void testEncherirImpossible() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenThrow(new ConflictException("Enchère impossible"));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 1, \"valeur\": 1}"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testEncherirPartieInexistante() throws Exception {
        when(gameService.encherir(eq(9L), eq("jean"), any(EnchereEntity.class)))
                .thenThrow(new NotFoundException("Partie ou manche introuvable"));

        mvc.perform(post("/api/game/parties/9/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 1, \"valeur\": 1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testEncherirValeurManquante() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenThrow(new InvalidPayloadException("Champs invalides ou manquants"));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testEncherirJoueurInconnu() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenThrow(new UnauthorizedException("Joueur inexistant"));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 1, \"valeur\": 1}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void testRevelerTuileFleur() throws Exception {
        when(gameService.revelerTuile(1L, "jean", "jean")).thenReturn(revelation(TypeTuile.FLEUR, 1, "EN_COURS"));

        mvc.perform(post("/api/game/parties/1/revelations").param("revelerJoueur", "jean"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tuile.id").value(1))
                .andExpect(jsonPath("$.tuile.type").value("FLEUR"))
                .andExpect(jsonPath("$.tuile.estCachee").value(false))
                .andExpect(jsonPath("$.set.id").value(2))
                .andExpect(jsonPath("$.defi.objectif").value(3))
                .andExpect(jsonPath("$.defi.fleursRevelees").value(1))
                .andExpect(jsonPath("$.defi.statut").value("EN_COURS"));
    }

    @Test
    public void testRevelerTuileCrane() throws Exception {
        when(gameService.revelerTuile(1L, "jean", "bob")).thenReturn(revelation(TypeTuile.CRANE, 0, "ECHOUE"));

        mvc.perform(post("/api/game/parties/1/revelations").param("revelerJoueur", "bob"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tuile.type").value("CRANE"))
                .andExpect(jsonPath("$.defi.statut").value("ECHOUE"));
    }

    @Test
    public void testRevelerTuileImpossible() throws Exception {
        when(gameService.revelerTuile(1L, "jean", "jean")).thenThrow(new ConflictException("Révélation impossible"));

        mvc.perform(post("/api/game/parties/1/revelations").param("revelerJoueur", "jean"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testRevelerTuileJoueurViseIntrouvable() throws Exception {
        when(gameService.revelerTuile(1L, "jean", "zoe")).thenThrow(new NotFoundException("Joueur a reveler tuile introuvable"));

        mvc.perform(post("/api/game/parties/1/revelations").param("revelerJoueur", "zoe"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testRevelerTuileSansJoueurVise() throws Exception {
        mvc.perform(post("/api/game/parties/1/revelations"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testQuitterPartieOK() throws Exception {
        mvc.perform(patch("/api/game/1/quitter"))
                .andExpect(status().isNoContent());
    }

    @Test
    public void testQuitterPartieJoueurAbsent() throws Exception {
        doThrow(new NotFoundException("Joueur inexistant")).when(gameService).quitterPartie(1L, "jean");

        mvc.perform(patch("/api/game/1/quitter"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testQuitterPartieJoueurInconnu() throws Exception {
        doThrow(new UnauthorizedException("Joueur inexistant")).when(gameService).quitterPartie(1L, "jean");

        mvc.perform(patch("/api/game/1/quitter"))
                .andExpect(status().isUnauthorized());
    }
}
