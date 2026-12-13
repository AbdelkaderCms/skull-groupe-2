import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import Controllers.MarketController;
import Exceptions.ConflictException;
import Exceptions.NotFoundException;
import Exceptions.UnauthorizedException;
import Mappers.SetMarketPlaceMapper;
import Services.MarketService;

// Pas de MockMvc : 2 @PatchMapping identiques dans MarketController → Ambiguous mapping
@ExtendWith(MockitoExtension.class)
class AcheterAspectTest {

    @Mock
    private MarketService service;

    private MarketController controller;

    @BeforeEach
    void preparer() {
        controller = new MarketController(service, new SetMarketPlaceMapper());
    }

    //  achat réussi → 200
    @Test
    void acheterAspect_niveau1_renvoie200() {
        doNothing().when(service).acheterAspect(3, "moussa");

        ResponseEntity<Void> reponse = controller.acheterAspect(3, "moussa");

        assertEquals(HttpStatus.OK, reponse.getStatusCode());
        verify(service).acheterAspect(3, "moussa");
    }

    // Pseudo inconnu → UnauthorizedException (401 côté API)
    @Test
    void acheterAspect_joueurInconnu_leveUnauthorized() {
        doThrow(new UnauthorizedException("Joueur inexistant"))
                .when(service).acheterAspect(3, "inconnu");

        assertThrows(UnauthorizedException.class,
                () -> controller.acheterAspect(3, "inconnu"));
    }

    // Aspect inexistant → NotFoundException (404)
    @Test
    void acheterAspect_aspectInexistant_leveNotFound() {
        doThrow(new NotFoundException("Set inexistant"))
                .when(service).acheterAspect(99, "moussa");

        assertThrows(NotFoundException.class,
                () -> controller.acheterAspect(99, "moussa"));
    }

    // Déjà possédé ou solde insuffisant → ConflictException (409)
    @Test
    void acheterAspect_dejaPossede_leveConflict() {
        doThrow(new ConflictException("Achat impossible:set déjà possédé"))
                .when(service).acheterAspect(3, "moussa");

        assertThrows(ConflictException.class,
                () -> controller.acheterAspect(3, "moussa"));
    }
}