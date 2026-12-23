package fr.miage.skull.Controllers;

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
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.Exceptions.UnauthorizedException;
import fr.miage.skull.mappers.SetMarketPlaceMapper;
import fr.miage.skull.services.MarketService;

// Test unitaire : définir l'aspect courant
@ExtendWith(MockitoExtension.class)
class DefinirAspectCourantTest {

    @Mock
    private MarketService service;

    private MarketController controller;

    @BeforeEach
    void preparer() {
        controller = new MarketController(service, new SetMarketPlaceMapper());
    }

    // Cas nominal → 200
    @Test
    void definirAspectCourant_niveau1_renvoie200() {
        UserDetails moussa = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        doNothing().when(service).definirAspectCourant(3, "moussa");

        ResponseEntity<Void> reponse = controller.changerAspectCourant(moussa, 3);

        assertEquals(HttpStatus.OK, reponse.getStatusCode());
        verify(service).definirAspectCourant(3, "moussa");
    }

    // Joueur inconnu → 401
    @Test
    void definirAspectCourant_joueurInconnu_leveUnauthorized() {
        UserDetails inconnu = User.withUsername("inconnu").password("x").roles("MEMBRE").build();
        doThrow(new UnauthorizedException("Joueur inexistant"))
                .when(service).definirAspectCourant(3, "inconnu");

        assertThrows(UnauthorizedException.class,
                () -> controller.changerAspectCourant(inconnu, 3));
    }

    // Aspect inexistant → 404
    @Test
    void definirAspectCourant_aspectInexistant_leveNotFound() {
        UserDetails moussa = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        doThrow(new NotFoundException("Set inexistant"))
                .when(service).definirAspectCourant(99, "moussa");

        assertThrows(NotFoundException.class,
                () -> controller.changerAspectCourant(moussa, 99));
    }

    // Aspect non possédé → 409 (ConflictException dans le service)
    @Test
    void definirAspectCourant_nonPossede_leveConflict() {
        UserDetails moussa = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        doThrow(new ConflictException("Set non possédé"))
                .when(service).definirAspectCourant(3, "moussa");

        assertThrows(ConflictException.class,
                () -> controller.changerAspectCourant(moussa, 3));
    }
}