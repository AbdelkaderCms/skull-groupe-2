package fr.miage.skull.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;

import fr.miage.skull.Entities.SetEntity;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.Models.SetMarketplaceData;
import fr.miage.skull.repositories.SetRepository;
import reactor.core.publisher.Mono;

// Tests de MarketService : la base des aspects est un mock, et le playerService est simulé :
// le WebClient répond toujours avec le membre voulu, sans vrai réseau, et on garde les requêtes envoyées
@ExtendWith(MockitoExtension.class)
class MarketServiceTest {

    @Mock
    private SetRepository setRepo; // faux repository des aspects

    // Requêtes envoyées au (faux) playerService, dans l'ordre
    private final List<ClientRequest> requetes = new ArrayList<>();

    // Fabrique un aspect avec son id et son prix (l'id est normalement généré par la base)
    private SetEntity set(Integer id, Integer prix) {
        SetEntity set = new SetEntity(prix);
        ReflectionTestUtils.setField(set, "id", id);
        return set;
    }

    // Fabrique le JSON d'un membre : sa monnaie, son aspect courant et les aspects qu'il possède
    private String membreJson(int monnaie, int courant, int... possedes) {
        String liste = IntStream.of(possedes).mapToObj(String::valueOf).collect(Collectors.joining(","));
        return "{\"id\":1,\"pseudo\":\"jean123\",\"points\":0,\"monnaie\":" + monnaie
                + ",\"estBanni\":false,\"set\":" + courant + ",\"setsPossedes\":[" + liste + "]}";
    }

    // Fabrique le service avec un faux playerService qui répond toujours ce JSON (et note chaque requête)
    private MarketService serviceAvecMembre(String json) {
        WebClient.Builder builder = WebClient.builder().exchangeFunction(requete -> {
            requetes.add(requete);
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(json)
                    .build());
        });
        return new MarketService(setRepo, builder, "http://player-service");
    }

    // ---------- consulterMarketplace ----------

    // La marketplace liste tous les aspects, avec "possédé" et "courant" selon le membre
    @Test
    void consulterMarketplace_indiquePossedeEtCourant() throws Exception {
        SetEntity set1 = set(1, 0);
        SetEntity set2 = set(2, 50);
        when(setRepo.findAll()).thenReturn(List.of(set1, set2));
        when(setRepo.findById(1)).thenReturn(Optional.of(set1));
        when(setRepo.findAllById(any())).thenReturn(List.of(set1));
        MarketService service = serviceAvecMembre(membreJson(100, 1, 1));

        List<SetMarketplaceData> resultat = service.consulterMarketplace("jean123");

        assertEquals(2, resultat.size());
        assertTrue(resultat.get(0).isPossede());
        assertTrue(resultat.get(0).isCourant());
        assertFalse(resultat.get(1).isPossede());
        assertFalse(resultat.get(1).isCourant());
    }

    // ---------- acheterAspect ----------

    // Achat valide : le service demande au playerService d'ajouter l'aspect (PATCH .../sets)
    @Test
    void acheterAspect_valide_demandeAjoutAuPlayerService() throws Exception {
        when(setRepo.findById(2)).thenReturn(Optional.of(set(2, 50)));
        MarketService service = serviceAvecMembre(membreJson(100, 1, 1));

        service.acheterAspect(2, "jean123");

        assertEquals(2, requetes.size()); // 1) lire le membre, 2) ajouter l'aspect
        assertEquals(HttpMethod.PATCH, requetes.get(1).method());
        assertEquals("/api/internal/membres/jean123/sets", requetes.get(1).url().getPath());
    }

    // Aspect inexistant : 404, et on n'a rien demandé d'autre au playerService que de lire le membre
    @Test
    void acheterAspect_aspectInconnu_lanceNotFound() {
        when(setRepo.findById(9)).thenReturn(Optional.empty());
        MarketService service = serviceAvecMembre(membreJson(100, 1, 1));

        assertThrows(NotFoundException.class, () -> service.acheterAspect(9, "jean123"));
        assertEquals(1, requetes.size());
    }

    // Aspect déjà possédé : 409, pas d'ajout
    @Test
    void acheterAspect_dejaPossede_lanceConflict() {
        when(setRepo.findById(2)).thenReturn(Optional.of(set(2, 50)));
        MarketService service = serviceAvecMembre(membreJson(100, 1, 1, 2));

        assertThrows(ConflictException.class, () -> service.acheterAspect(2, "jean123"));
        assertEquals(1, requetes.size());
    }

    // Monnaie insuffisante : 409, pas d'ajout
    @Test
    void acheterAspect_monnaieInsuffisante_lanceConflict() {
        when(setRepo.findById(2)).thenReturn(Optional.of(set(2, 50)));
        MarketService service = serviceAvecMembre(membreJson(10, 1, 1));

        assertThrows(ConflictException.class, () -> service.acheterAspect(2, "jean123"));
        assertEquals(1, requetes.size());
    }

    // ---------- definirAspectCourant ----------

    // Aspect possédé : le service demande au playerService de le mettre en courant (PATCH .../set/2)
    @Test
    void definirAspectCourant_possede_demandeLeChangementAuPlayerService() throws Exception {
        when(setRepo.findById(2)).thenReturn(Optional.of(set(2, 50)));
        MarketService service = serviceAvecMembre(membreJson(100, 1, 1, 2));

        service.definirAspectCourant(2, "jean123");

        assertEquals(2, requetes.size());
        assertEquals(HttpMethod.PATCH, requetes.get(1).method());
        assertEquals("/api/internal/membres/jean123/set/2", requetes.get(1).url().getPath());
    }

    // Aspect inexistant : 404
    @Test
    void definirAspectCourant_aspectInconnu_lanceNotFound() {
        when(setRepo.findById(9)).thenReturn(Optional.empty());
        MarketService service = serviceAvecMembre(membreJson(100, 1, 1));

        assertThrows(NotFoundException.class, () -> service.definirAspectCourant(9, "jean123"));
    }

    // Aspect non possédé : 409, pas de changement
    @Test
    void definirAspectCourant_nonPossede_lanceConflict() {
        when(setRepo.findById(2)).thenReturn(Optional.of(set(2, 50)));
        MarketService service = serviceAvecMembre(membreJson(100, 1, 1));

        assertThrows(ConflictException.class, () -> service.definirAspectCourant(2, "jean123"));
        assertEquals(1, requetes.size());
    }
}