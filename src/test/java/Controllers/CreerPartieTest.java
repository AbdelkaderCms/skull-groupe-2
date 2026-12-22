import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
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
import skull.DTOs.JoueurResponseDTO;
import skull.DTOs.PartieResponseDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.PartieEntity;
import skull.Exceptions.InvalidPayloadException;
import skull.Mappers.EnchereMapper;
import skull.Mappers.PartieResponseMapper;
import skull.Mappers.RevelationMapper;
import skull.Services.GameService;

// Test unitaire : création de partie via GameController
@ExtendWith(MockitoExtension.class)
class CreerPartieTest {

    @Mock
    private GameService service; // mocké

    @Mock
    private EnchereMapper enchereMapper; // requis par le constructeur

    @Mock
    private RevelationMapper revelationMapper; // requis par le constructeur

    private GameController controller;

    @BeforeEach
    void preparer() {
        controller = new GameController(
                service,
                new PartieResponseMapper(),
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
        ReflectionTestUtils.setField(createur, "id", 1L);

        JoueurEntity ia = new JoueurEntity();
        ia.setPseudo("AliceIA");
        ReflectionTestUtils.setField(ia, "id", 2L);

        List<JoueurEntity> joueurs = new ArrayList<>();
        joueurs.add(createur);
        joueurs.add(ia);
        ReflectionTestUtils.setField(partie, "joueurs", joueurs);

        doReturn(partie)
                .when(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));

        UserDetails user = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        CreerPartieDTO dto = new CreerPartieDTO(1, 4);
        ResponseEntity<PartieResponseDTO> reponse = controller.creerPartie(user, dto);

        assertEquals(HttpStatus.CREATED, reponse.getStatusCode());
        assertEquals(12L, reponse.getBody().getId());

        List<String> pseudos = reponse.getBody().getPseudoJoueurs()
                .stream().map(JoueurResponseDTO::getPseudo).toList();
        assertTrue(pseudos.contains("moussa"));
        assertTrue(pseudos.contains("AliceIA"));
        assertEquals(4, reponse.getBody().getNbJoueurs());
        assertEquals(1, reponse.getBody().getNbIA());

        verify(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));
    }

    // Cas d'erreur : champs invalides → InvalidPayloadException (400 côté API)
    @Test
    void creerPartie_champsInvalides_leveInvalidPayload() {
        doThrow(new InvalidPayloadException("Nombre de joueurs invalide"))
                .when(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));

        UserDetails user = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        CreerPartieDTO dto = new CreerPartieDTO(0, 10);

        assertThrows(InvalidPayloadException.class,
                () -> controller.creerPartie(user, dto));
    }
}