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
import skull.DTOs.JoueurResponseDTO;
import skull.DTOs.PartieResponseDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.PartieEntity;
import skull.Mappers.EnchereMapper;
import skull.Mappers.PartieResponseMapper;
import skull.Mappers.RevelationMapper;
import skull.Services.GameService;

// Test unitaire : création de partie via GameController (sans MockMvc)
@ExtendWith(MockitoExtension.class)
class CreerPartieTest {

    @Mock
    private GameService service; 

    @Mock
    private EnchereMapper enchereMapper; 

    @Mock
    private RevelationMapper revelationMapper; 

    private GameController controller;

    @BeforeEach
    void preparer() {
        // Vrai mapper main : PartieResponseMapper (plus CreerPartieResponseMapper)
        controller = new GameController(
                service,
                new PartieResponseMapper(),
                enchereMapper,
                revelationMapper
        );
    }

    // Cas nominal : 4 joueurs / 1 IA → 201 Created
    @Test
    void creerPartie_niveau1_renvoie201() {
        // Partie fictive renvoyée par le service mocké
        PartieEntity partie = new PartieEntity(4, 1);
        ReflectionTestUtils.setField(partie, "id", 12L); 

        // Joueurs de la partie (le mapper lit id + pseudo)
        JoueurEntity createur = new JoueurEntity();
        createur.setPseudo("moussa");
        ReflectionTestUtils.setField(createur, "id", 1L);

        JoueurEntity ia = new JoueurEntity();
        ia.setPseudo("AliceIA");
        ReflectionTestUtils.setField(ia, "id", 2L);

        // PartieEntity.joueurs est une List
        List<JoueurEntity> joueurs = new ArrayList<>();
        joueurs.add(createur);
        joueurs.add(ia);
        ReflectionTestUtils.setField(partie, "joueurs", joueurs);

        // doReturn : quand creePartie est appelé → on renvoie notre partie
        doReturn(partie)
                .when(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));

        // Utilisateur connecté (Spring Security)
        UserDetails user = User.withUsername("moussa")
                .password("x")
                .roles("MEMBRE")
                .build();

        CreerPartieDTO dto = new CreerPartieDTO(1, 4); // nbIA, nbJoueurs
        ResponseEntity<PartieResponseDTO> reponse = controller.creerPartie(user, dto);

        // Vérifications HTTP
        assertEquals(HttpStatus.CREATED, reponse.getStatusCode());
        assertEquals(12L, reponse.getBody().getId());

        // Sur main, getPseudoJoueurs() renvoie une List<JoueurResponseDTO>
        List<String> pseudos = reponse.getBody().getPseudoJoueurs()
                .stream()
                .map(JoueurResponseDTO::getPseudo)
                .toList();
        assertTrue(pseudos.contains("moussa"));
        assertTrue(pseudos.contains("AliceIA"));

        // Sur main, le mapper n'inverse plus nbJoueurs / nbIA
        assertEquals(4, reponse.getBody().getNbJoueurs());
        assertEquals(1, reponse.getBody().getNbIA());

        verify(service).creePartie(any(CreerPartieDTO.class), eq("moussa"));
    }
}