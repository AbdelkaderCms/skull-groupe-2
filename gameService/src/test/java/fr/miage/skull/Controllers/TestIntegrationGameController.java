package fr.miage.skull.Controllers;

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
import fr.miage.skull.Entities.*;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.ForbiddenException;
import fr.miage.skull.Exceptions.InvalidPayloadException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.GlobalExceptionHandler;
import fr.miage.skull.Models.EtatMancheData;
import fr.miage.skull.Models.JoueurPartie;
import fr.miage.skull.Models.RevelationData;
import fr.miage.skull.mappers.EnchereMapper;
import fr.miage.skull.mappers.PartieResponseMapper;
import fr.miage.skull.mappers.RevelationMapper;
import fr.miage.skull.services.GameService;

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

    private EnchereEntity enchere(String pseudo, int valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        enchere.setId(100);
        enchere.setJoueurEntity(new JoueurPartie(pseudo, 1));
        return enchere;
    }

    private MancheEntity manche(String challenger) {
        MancheEntity manche = new MancheEntity();
        manche.setId(5);
        manche.setJoueurEntity(challenger);
        return manche;
    }

    private RevelationData revelation(TypeTuile type, int fleurs, String statut) {
        TuileEntity tuile = new TuileEntity();
        tuile.setId(1);
        tuile.setType(type);
        RevelationEntity revelation = new RevelationEntity(new JoueurPartie("jean", 2), tuile, "jean");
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
    public void testConsulterEnchereCouranteSansEnchere() throws Exception {
        when(gameService.consulterEnchereCourante(1L)).thenReturn(null);

        mvc.perform(get("/api/game/parties/1/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enchereCourante").value(nullValue()))
                .andExpect(jsonPath("$.enchereMinimale").value(1));
    }

    @Test
    public void testConsulterEnchereCouranteAvecEnchere() throws Exception {
        when(gameService.consulterEnchereCourante(1L)).thenReturn(enchere("lea", 2));

        mvc.perform(get("/api/game/parties/1/encheres/courante").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enchereCourante.joueur").value("lea"))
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
                .thenReturn(new EtatMancheData(manche(null), enchere("jean", 2)));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueur\": \"jean\", \"valeur\": 2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mancheId").value(5))
                .andExpect(jsonPath("$.enCours").value(true))
                .andExpect(jsonPath("$.phase").value("ENCHERES"))
                .andExpect(jsonPath("$.enchereCourante.joueur").value("jean"))
                .andExpect(jsonPath("$.enchereCourante.valeur").value(2))
                .andExpect(jsonPath("$.challenger").doesNotExist());
    }

    @Test
    public void testEncherirDesigneLeChallenger() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenReturn(new EtatMancheData(manche("jean"), enchere("jean", 3)));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueur\": \"jean\", \"valeur\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("RESOLUTION"))
                .andExpect(jsonPath("$.challenger").value("jean"));
    }

    @Test
    public void testEncherirImpossible() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenThrow(new ConflictException("Enchère impossible"));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueur\": \"jean\", \"valeur\": 1}"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testEncherirPartieInexistante() throws Exception {
        when(gameService.encherir(eq(9L), eq("jean"), any(EnchereEntity.class)))
                .thenThrow(new NotFoundException("Partie ou manche introuvable"));

        mvc.perform(post("/api/game/parties/9/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueur\": \"jean\", \"valeur\": 1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testEncherirValeurManquante() throws Exception {
        when(gameService.encherir(eq(1L), eq("jean"), any(EnchereEntity.class)))
                .thenThrow(new InvalidPayloadException("Champs invalides ou manquants"));

        mvc.perform(post("/api/game/parties/1/encheres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueur\": \"jean\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testRevelerTuileFleur() throws Exception {
        when(gameService.revelerTuile(1L, "jean", "jean")).thenReturn(revelation(TypeTuile.FLEUR, 1, "EN_COURS"));

        mvc.perform(post("/api/game/parties/1/revelations").param("revelerJoueur", "jean"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tuile.id").value(1))
                .andExpect(jsonPath("$.tuile.type").value("FLEUR"))
                .andExpect(jsonPath("$.tuile.estCachee").value(false))
                .andExpect(jsonPath("$.set").value(2))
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

    private PartieEntity partieEnAttente() {
        PartieEntity partie = new PartieEntity(3);
        ReflectionTestUtils.setField(partie, "id", 1L);
        partie.ajoutJoueur(new JoueurPartie("jean", 1));
        partie.ajoutJoueur(new JoueurPartie("AliceIA", 1));
        partie.ajoutJoueurIA("AliceIA");
        return partie;
    }

    @Test
    public void testConsulterToutesParties() throws Exception {
        when(gameService.consulterToutesParties()).thenReturn(List.of(partieEnAttente()));

        mvc.perform(get("/api/game/parties").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nbJoueurs").value(3))
                .andExpect(jsonPath("$[0].nbIA").value(1))
                .andExpect(jsonPath("$[0].pseudoJoueurs[0].pseudo").value("jean"))
                .andExpect(jsonPath("$[0].pseudoJoueurs[0].estMembre").value(true))
                .andExpect(jsonPath("$[0].pseudoJoueurs[1].estMembre").value(false));
    }

    @Test
    public void testConsulterPartie() throws Exception {
        when(gameService.consulterPartie(1L)).thenReturn(partieEnAttente());

        mvc.perform(get("/api/game/parties/1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    public void testConsulterPartieInexistante() throws Exception {
        when(gameService.consulterPartie(9L)).thenThrow(new NotFoundException("Partie introuvable"));

        mvc.perform(get("/api/game/parties/9").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testPoserUneTuileOK() throws Exception {
        mvc.perform(post("/api/game/parties/1/tuiles").param("tuileId", "2"))
                .andExpect(status().isOk());
    }

    @Test
    public void testPoserUneTuileIdentifiantInvalide() throws Exception {
        doThrow(new InvalidPayloadException("Identifiant tuile invalide")).when(gameService).poserUneTuile(4, "jean", 1L);

        mvc.perform(post("/api/game/parties/1/tuiles").param("tuileId", "4"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testPoserUneTuilePasSonTour() throws Exception {
        doThrow(new ForbiddenException("Ce n'est pas le tour du joueur")).when(gameService).poserUneTuile(2, "jean", 1L);

        mvc.perform(post("/api/game/parties/1/tuiles").param("tuileId", "2"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void testPoserUneTuileDejaPosee() throws Exception {
        doThrow(new ConflictException("Tuile déjà posée")).when(gameService).poserUneTuile(2, "jean", 1L);

        mvc.perform(post("/api/game/parties/1/tuiles").param("tuileId", "2"))
                .andExpect(status().isConflict());
    }

    @Test
    public void testPoserUneTuileSansIdentifiant() throws Exception {
        mvc.perform(post("/api/game/parties/1/tuiles"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testPasserSonTourOK() throws Exception {
        mvc.perform(post("/api/game/parties/1/passerTour"))
                .andExpect(status().isOk());
    }

    @Test
    public void testPasserSonTourPasSonTour() throws Exception {
        doThrow(new ForbiddenException("Ce n'est pas le tour du joueur")).when(gameService).passerSonTour("jean", 1L);

        mvc.perform(post("/api/game/parties/1/passerTour"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void testPasserSonTourSansEnchere() throws Exception {
        doThrow(new ConflictException("Aucune enchere en cours")).when(gameService).passerSonTour("jean", 1L);

        mvc.perform(post("/api/game/parties/1/passerTour"))
                .andExpect(status().isConflict());
    }
}
