import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import org.springframework.test.util.ReflectionTestUtils;

import Controllers.MarketController;
import DTOs.SetMarketplaceDTO;
import Entities.SetEntity;
import Exceptions.UnauthorizedException;
import Mappers.SetMarketPlaceMapper;
import Models.SetMarketplaceData;
import Services.MarketService;

// Pas de MockMvc : 2 @PatchMapping identiques dans MarketController → Ambiguous mapping
@ExtendWith(MockitoExtension.class)
class ConsulterMarketplaceTest {

    @Mock
    private MarketService service;

    private MarketController controller;

    @BeforeEach
    void preparer() {
        controller = new MarketController(service, new SetMarketPlaceMapper());
    }

    // Cas OK : 200 avec un aspect (id, prix, possede, courant)
    @Test
    void consulterMarketplace_niveau1_renvoie200() {
        SetEntity set = new SetEntity(12);
        ReflectionTestUtils.setField(set, "id", 3);

        doReturn(List.of(new SetMarketplaceData(set, true, true)))
                .when(service).consulterMarketplace("moussa");

        ResponseEntity<List<SetMarketplaceDTO>> reponse = controller.consulterMarketplace("moussa");

        assertEquals(HttpStatus.OK, reponse.getStatusCode());
        assertEquals(1, reponse.getBody().size());
        assertEquals(3, reponse.getBody().get(0).getId());
        assertEquals(12, reponse.getBody().get(0).getPrix());
        assertTrue(reponse.getBody().get(0).isPossede());
        assertTrue(reponse.getBody().get(0).isCourant());
        verify(service).consulterMarketplace("moussa");
    }

    // Pseudo inconnu : le service lève UnauthorizedException
    @Test
    void consulterMarketplace_joueurInconnu_renvoie401() {
        doThrow(new UnauthorizedException("Joueur inexistant"))
                .when(service).consulterMarketplace("inconnu");

        assertThrows(UnauthorizedException.class,
                () -> controller.consulterMarketplace("inconnu"));
    }
}