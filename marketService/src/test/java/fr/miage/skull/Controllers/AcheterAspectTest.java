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

// Test unitaire : achat d'aspect
@ExtendWith(MockitoExtension.class)
class AcheterAspectTest {

    @Mock
    private MarketService service;

    private MarketController controller;

    @BeforeEach
    void preparer() {
        controller = new MarketController(service, new SetMarketPlaceMapper());
    }

    // Cas nominal → 200
    @Test
    void acheterAspect_niveau1_renvoie200() {
        UserDetails moussa = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        doNothing().when(service).acheterAspect(3, "moussa");

        ResponseEntity<Void> reponse = controller.acheterAspect(moussa, 3);

        assertEquals(HttpStatus.OK, reponse.getStatusCode());
        verify(service).acheterAspect(3, "moussa");
    }

    // Joueur inconnu → 401
    @Test
    void acheterAspect_joueurInconnu_leveUnauthorized() {
        UserDetails inconnu = User.withUsername("inconnu").password("x").roles("MEMBRE").build();
        doThrow(new UnauthorizedException("Joueur inexistant"))
                .when(service).acheterAspect(3, "inconnu");

        assertThrows(UnauthorizedException.class,
                () -> controller.acheterAspect(inconnu, 3));
    }

    // Aspect inexistant → 404
    @Test
    void acheterAspect_aspectInexistant_leveNotFound() {
        UserDetails moussa = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        doThrow(new NotFoundException("Set inexistant"))
                .when(service).acheterAspect(99, "moussa");

        assertThrows(NotFoundException.class,
                () -> controller.acheterAspect(moussa, 99));
    }

    // Déjà possédé → 409
    @Test
    void acheterAspect_dejaPossede_leveConflict() {
        UserDetails moussa = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        doThrow(new ConflictException("Achat impossible:set déjà possédé"))
                .when(service).acheterAspect(3, "moussa");

        assertThrows(ConflictException.class,
                () -> controller.acheterAspect(moussa, 3));
    }

    // Monnaie insuffisante → 409
    @Test
    void acheterAspect_monnaieInsuffisante_leveConflict() {
        UserDetails moussa = User.withUsername("moussa").password("x").roles("MEMBRE").build();
        doThrow(new ConflictException("Achat impossible:monnaie manquante"))
                .when(service).acheterAspect(3, "moussa");

        assertThrows(ConflictException.class,
                () -> controller.acheterAspect(moussa, 3));
    }
}