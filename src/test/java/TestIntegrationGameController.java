import Controllers.GameController;
import Entities.*;
import Exceptions.ConflictException;
import Exceptions.ForbiddenException;
import Exceptions.InvalidPayloadException;
import Exceptions.NotFoundException;
import Exceptions.UnauthorizedException;
import Mappers.CreerPartieResponseMapper;
import Mappers.EnchereMapper;
import Mappers.RevelationMapper;
import Models.EtatMancheData;
import Models.RevelationData;
import Services.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashSet;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ContextConfiguration(classes = {GameController.class,
        GlobalExceptionHandler.class,
        CreerPartieResponseMapper.class,
        EnchereMapper.class,
        RevelationMapper.class})
@AutoConfigureMockMvc
public class TestIntegrationGameController {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private GameService gameService;

    private MembreEntity membre(Long id) {
        MembreEntity membre = new MembreEntity();
        membre.setId(id);
        return membre;
    }

    private EnchereEntity enchere(Long joueurId, int valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        enchere.setId(100);
        enchere.setMembreEntity(membre(joueurId));
        return enchere;
    }

    private MancheEntity manche(JoueurEntity joueurCourant, JoueurEntity challenger) {
        MancheEntity manche = new MancheEntity();
        manche.setId(5);
        manche.setEstEnCours(true);
        manche.setJoueurCourant(joueurCourant);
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
        MembreEntity proprietaire = membre(4L);
        proprietaire.setSetEntity(set);
        RevelationEntity revelation = new RevelationEntity(membre(3L), tuile, proprietaire);
        revelation.setId(101);
        return new RevelationData(revelation, 3, fleurs, statut);
    }

    @Test
    public void testRejoindrePartieOK() throws Exception {
        mvc.perform(patch("/api/game/1/joueur").param("pseudo", "bob"))
                .andExpect(status().isNoContent());
    }

    @Test
    public void testRejoindrePartieEnCours() throws Exception {
        doThrow(new ConflictException("Partie en cours")).when(gameService).rejoindrePartie(1L, "bob");

        mvc.perform(patch("/api/game/1/joueur").param("pseudo", "bob"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testRejoindrePartieComplete() throws Exception {
        doThrow(new ConflictException("Partie complète")).when(gameService).rejoindrePartie(1L, "zoe");

        mvc.perform(patch("/api/game/1/joueur").param("pseudo", "zoe"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testRejoindrePartieInexistante() throws Exception {
        doThrow(new NotFoundException("Partie inexistante")).when(gameService).rejoindrePartie(9L, "bob");

        mvc.perform(patch("/api/game/9/joueur").param("pseudo", "bob"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testRejoindrePartieJoueurInconnu() throws Exception {
        doThrow(new UnauthorizedException("Joueur inexistant")).when(gameService).rejoindrePartie(1L, "inconnu");

        mvc.perform(patch("/api/game/1/joueur").param("pseudo", "inconnu"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void testRejoindrePartieSansPseudo() throws Exception {
        mvc.perform(patch("/api/game/1/joueur"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testConsulterEnchereCouranteSansEnchere() throws Exception {
        given(gameService.consulterEnchereCourante(1L, 5)).willReturn(null);

        mvc.perform(get("/api/game/1/manches/5/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enchereCourante").value(nullValue()))
                .andExpect(jsonPath("$.enchereMinimale").value(1));
    }

    @Test
    public void testConsulterEnchereCouranteAvecEnchere() throws Exception {
        given(gameService.consulterEnchereCourante(1L, 5)).willReturn(enchere(3L, 2));

        mvc.perform(get("/api/game/1/manches/5/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enchereCourante.joueurId").value(3))
                .andExpect(jsonPath("$.enchereCourante.valeur").value(2))
                .andExpect(jsonPath("$.enchereMinimale").value(3));
    }

    @Test
    public void testConsulterEnchereCouranteMancheIntrouvable() throws Exception {
        given(gameService.consulterEnchereCourante(1L, 99)).willThrow(new NotFoundException("Manche introuvable"));

        mvc.perform(get("/api/game/1/manches/99/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testEncherirEncheresContinuent() throws Exception {
        given(gameService.encherir(eq(1L), eq(5), eq("jean"), any(EnchereEntity.class)))
                .willReturn(new EtatMancheData(manche(membre(4L), null), enchere(3L, 2)));

        mvc.perform(post("/api/game/1/manches/5/encheres").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3, \"valeur\": 2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mancheId").value(5))
                .andExpect(jsonPath("$.enCours").value(true))
                .andExpect(jsonPath("$.phase").value("ENCHERES"))
                .andExpect(jsonPath("$.enchereCourante.joueurId").value(3))
                .andExpect(jsonPath("$.enchereCourante.valeur").value(2))
                .andExpect(jsonPath("$.joueurCouranteId").value(4))
                .andExpect(jsonPath("$.challengerId").doesNotExist());
    }

    @Test
    public void testEncherirDesigneLeChallenger() throws Exception {
        given(gameService.encherir(eq(1L), eq(5), eq("jean"), any(EnchereEntity.class)))
                .willReturn(new EtatMancheData(manche(membre(3L), membre(3L)), enchere(3L, 7)));

        mvc.perform(post("/api/game/1/manches/5/encheres").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3, \"valeur\": 7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("RESOLUTION"))
                .andExpect(jsonPath("$.challengerId").value(3))
                .andExpect(jsonPath("$.joueurCouranteId").doesNotExist());
    }

    @Test
    public void testEncherirImpossible() throws Exception {
        given(gameService.encherir(eq(1L), eq(5), eq("jean"), any(EnchereEntity.class)))
                .willThrow(new ConflictException("Enchère impossible"));

        mvc.perform(post("/api/game/1/manches/5/encheres").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3, \"valeur\": 1}"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testEncherirMancheIntrouvable() throws Exception {
        given(gameService.encherir(eq(1L), eq(99), eq("jean"), any(EnchereEntity.class)))
                .willThrow(new NotFoundException("Partie ou manche introuvable"));

        mvc.perform(post("/api/game/1/manches/99/encheres").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3, \"valeur\": 1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testEncherirValeurManquante() throws Exception {
        given(gameService.encherir(eq(1L), eq(5), eq("jean"), any(EnchereEntity.class)))
                .willThrow(new InvalidPayloadException("Champs invalides ou manquants"));

        mvc.perform(post("/api/game/1/manches/5/encheres").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testEncherirJoueurInconnu() throws Exception {
        given(gameService.encherir(eq(1L), eq(5), eq("inconnu"), any(EnchereEntity.class)))
                .willThrow(new UnauthorizedException("Joueur inexistant"));

        mvc.perform(post("/api/game/1/manches/5/encheres").param("pseudo", "inconnu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3, \"valeur\": 1}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void testRevelerTuileFleur() throws Exception {
        given(gameService.revelerTuile(1L, 5, "jean", 3L)).willReturn(revelation(TypeTuile.FLEUR, 1, "EN_COURS"));

        mvc.perform(post("/api/game/1/manches/5/revelations").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3}"))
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
        given(gameService.revelerTuile(1L, 5, "jean", 3L)).willReturn(revelation(TypeTuile.CRANE, 1, "ECHOUE"));

        mvc.perform(post("/api/game/1/manches/5/revelations").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tuile.type").value("CRANE"))
                .andExpect(jsonPath("$.defi.statut").value("ECHOUE"));
    }

    @Test
    public void testRevelerTuileImpossible() throws Exception {
        given(gameService.revelerTuile(1L, 5, "bob", 2L)).willThrow(new ConflictException("Révélation impossible"));

        mvc.perform(post("/api/game/1/manches/5/revelations").param("pseudo", "bob")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 2}"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testRevelerTuileMancheIntrouvable() throws Exception {
        given(gameService.revelerTuile(1L, 99, "jean", 3L)).willThrow(new NotFoundException("Partie ou manche introuvable"));

        mvc.perform(post("/api/game/1/manches/99/revelations").param("pseudo", "jean")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurId\": 3}"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testQuitterPartieOK() throws Exception {
        mvc.perform(patch("/api/game/1/joueurs/3").param("pseudo", "lea"))
                .andExpect(status().isNoContent());
    }

    @Test
    public void testQuitterPartiePourUnAutreJoueur() throws Exception {
        doThrow(new ForbiddenException("Accès Interdit")).when(gameService).quitterPartie(1L, 2L, "jean");

        mvc.perform(patch("/api/game/1/joueurs/2").param("pseudo", "jean"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void testQuitterPartieJoueurInexistant() throws Exception {
        doThrow(new NotFoundException("Joueur inexistant")).when(gameService).quitterPartie(1L, 9L, "jean");

        mvc.perform(patch("/api/game/1/joueurs/9").param("pseudo", "jean"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testQuitterPartieJoueurInconnu() throws Exception {
        doThrow(new UnauthorizedException("Joueur inexistant")).when(gameService).quitterPartie(1L, 1L, "inconnu");

        mvc.perform(patch("/api/game/1/joueurs/1").param("pseudo", "inconnu"))
                .andExpect(status().isUnauthorized());
    }
}
