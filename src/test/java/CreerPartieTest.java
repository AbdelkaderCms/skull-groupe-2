import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import Controllers.GameController;
import DTOs.CreerPartieDTO;
import DTOs.CreerPartieResponseDTO;
import Entities.JoueurEntity;
import Entities.PartieEntity;
import Mappers.CreerPartieResponseMapper;
import Mappers.EnchereMapper;
import Services.GameService;

// Appel direct du controller (comme ConsulterMarketplaceTest)
@ExtendWith(MockitoExtension.class)
class CreerPartieTest {

    @Mock
    private GameService service;

    @Mock
    private EnchereMapper enchereMapper; // requis par le constructeur, pas utilisé ici

    private GameController controller;

    @BeforeEach
    void preparer() {
        controller = new GameController(service, new CreerPartieResponseMapper(), enchereMapper);
    }

    // Cas OK : 4 joueurs / 1 IA → 201
    @Test
    void creerPartie_niveau1_renvoie201() {
        PartieEntity partie = new PartieEntity(4, 1);
        ReflectionTestUtils.setField(partie, "id", 12L);

        JoueurEntity createur = new JoueurEntity();
        createur.setPseudo("moussa");
        JoueurEntity ia = new JoueurEntity();
        ia.setPseudo("AliceIA");

        Set<JoueurEntity> joueurs = new HashSet<>();
        joueurs.add(createur);
        joueurs.add(ia);
        ReflectionTestUtils.setField(partie, "joueurs", joueurs);

        doReturn(partie)
                .when(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));

        CreerPartieDTO dto = new CreerPartieDTO(1, 4); // nbIA, nbJoueurs
        ResponseEntity<CreerPartieResponseDTO> reponse = controller.creerPartie(dto, "moussa");

        assertEquals(HttpStatus.CREATED, reponse.getStatusCode());
        assertEquals(12L, reponse.getBody().getId());
        assertTrue(reponse.getBody().getPseudoJoueurs().contains("moussa"));
        assertTrue(reponse.getBody().getPseudoJoueurs().contains("AliceIA"));
        // Le mapper inverse actuellement nbJoueurs et nbIA
        assertEquals(1, reponse.getBody().getNbJoueurs());
        assertEquals(4, reponse.getBody().getNbIA());

        verify(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));
    }
}