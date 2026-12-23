package fr.miage.skull.Controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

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

import fr.miage.skull.DTOs.CreerPartieDTO;
import fr.miage.skull.DTOs.JoueurResponseDTO;
import fr.miage.skull.DTOs.PartieResponseDTO;
import fr.miage.skull.Entities.PartieEntity;
import fr.miage.skull.Exceptions.InvalidPayloadException;
import fr.miage.skull.Models.JoueurPartie;
import fr.miage.skull.mappers.EnchereMapper;
import fr.miage.skull.mappers.PartieResponseMapper;
import fr.miage.skull.mappers.RevelationMapper;
import fr.miage.skull.services.GameService;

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
        PartieEntity partie = new PartieEntity(4);
        ReflectionTestUtils.setField(partie, "id", 12L);

        // Les joueurs d'une partie sont maintenant des JoueurPartie
        partie.ajoutJoueur(new JoueurPartie("moussa", 1));
        partie.ajoutJoueur(new JoueurPartie("AliceIA", 1));
        partie.ajoutJoueurIA("AliceIA"); // nbIA = taille de joueursIA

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