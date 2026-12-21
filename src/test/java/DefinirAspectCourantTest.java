import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doNothing;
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

import skull.Controllers.MarketController;
import skull.Mappers.SetMarketPlaceMapper;
import skull.Services.MarketService;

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
}