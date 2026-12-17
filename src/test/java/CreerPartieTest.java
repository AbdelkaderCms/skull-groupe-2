import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import skull.Controllers.GameController;
import skull.DTOs.CreerPartieDTO;
import skull.DTOs.CreerPartieResponseDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.PartieEntity;
import skull.Mappers.CreerPartieResponseMapper;
import skull.Mappers.EnchereMapper;
import skull.Mappers.RevelationMapper;
import skull.Services.GameService;

// Test unitaire : création de partie via GameController (sans MockMvc)
@ExtendWith(MockitoExtension.class)
class CreerPartieTest {

    @Mock
    private GameService service;

    @Mock
    private EnchereMapper enchereMapper; // requis par le constructeur

    @Mock
    private RevelationMapper revelationMapper; // requis par le constructeur

    private GameController controller;

    @BeforeEach
    void preparer() {
        controller = new GameController(
                service,
                new CreerPartieResponseMapper(),
                enchereMapper,
                revelationMapper
        );
    }

    // Cas nominal : 4 joueurs / 1 IA → 201
    @Test
    void creerPartie_niveau1_renvoie201() {
        PartieEntity partie = new PartieEntity(4, 1);
        ReflectionTestUtils.setField(partie, "id", 12L);

        JoueurEntity createur = new JoueurEntity();
        createur.setPseudo("moussa");
        JoueurEntity ia = new JoueurEntity();
        ia.setPseudo("AliceIA");

        // PartieEntity.joueurs est une List
        List<JoueurEntity> joueurs = new ArrayList<>();
        joueurs.add(createur);
        joueurs.add(ia);
        ReflectionTestUtils.setField(partie, "joueurs", joueurs);

        doReturn(partie)
                .when(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));

        UserDetails user = User.withUsername("moussa")
                .password("x")
                .roles("MEMBRE")
                .build();

        CreerPartieDTO dto = new CreerPartieDTO(1, 4); // nbIA, nbJoueurs
        ResponseEntity<CreerPartieResponseDTO> reponse = controller.creerPartie(user, dto);

        assertEquals(HttpStatus.CREATED, reponse.getStatusCode());
        assertEquals(12L, reponse.getBody().getId());
        assertTrue(reponse.getBody().getPseudoJoueurs().contains("moussa"));
        assertTrue(reponse.getBody().getPseudoJoueurs().contains("AliceIA"));
        // Le mapper inverse encore nbJoueurs et nbIA
        assertEquals(1, reponse.getBody().getNbJoueurs());
        assertEquals(4, reponse.getBody().getNbIA());

        verify(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));
    }
}