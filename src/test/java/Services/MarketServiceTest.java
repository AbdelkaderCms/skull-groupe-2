package Services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import skull.Entities.MembreEntity;
import skull.Entities.SetEntity;
import skull.Exceptions.ConflictException;
import skull.Exceptions.NotFoundException;
import skull.Exceptions.UnauthorizedException;
import skull.Models.SetMarketplaceData;
import skull.Repositories.MembreRepository;
import skull.Repositories.SetRepository;
import skull.Services.MarketService;

// Tests de MarketService : les repositories sont des mocks, pas de vraie base
@ExtendWith(MockitoExtension.class)
class MarketServiceTest {

    @Mock
    private MembreRepository membreRepo; // faux repository des membres

    @Mock
    private SetRepository setRepo; // faux repository des sets (aspects)

    @InjectMocks
    private MarketService service;

    // Fabrique un set avec son identifiant et son prix (l'id est géré par la base : on le fixe à la main)
    private SetEntity set(Integer id, Integer prix) {
        SetEntity set = new SetEntity(prix);
        ReflectionTestUtils.setField(set, "id", id);
        return set;
    }

    // Fabrique un membre avec sa monnaie
    private MembreEntity membre(Integer monnaie) {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo("jean123");
        membre.setMonnaie(monnaie);
        return membre;
    }

    // Prépare le mock : "jean123" existe et correspond à ce membre
    private void membreExiste(MembreEntity membre) {
        when(membreRepo.existsByPseudo("jean123")).thenReturn(true);
        when(membreRepo.findByPseudo("jean123")).thenReturn(Optional.of(membre));
    }

    // ---------- consulterMarketplace ----------

    // Un pseudo inconnu est refusé (401)
    @Test
    void consulterMarketplace_joueurInconnu_lanceUnauthorized() {
        when(membreRepo.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> service.consulterMarketplace("inconnu"));
    }

    // Chaque set est renvoyé avec deux indicateurs : possédé par le membre, et set courant
    @Test
    void consulterMarketplace_indiquePossedeEtCourant() {
        SetEntity gratuit = set(1, 0);
        SetEntity payant = set(2, 50);
        MembreEntity membre = membre(100);
        membre.addSetPossedes(gratuit);
        membre.setSetEntity(gratuit);
        membreExiste(membre);
        when(setRepo.findAll()).thenReturn(List.of(gratuit, payant));

        List<SetMarketplaceData> resultat = service.consulterMarketplace("jean123");

        assertEquals(2, resultat.size());
        assertTrue(resultat.get(0).isPossede());   // le set gratuit est possédé...
        assertTrue(resultat.get(0).isCourant());   // ... et c'est le set courant
        assertFalse(resultat.get(1).isPossede());  // le set payant n'est pas possédé
        assertFalse(resultat.get(1).isCourant());
    }

    // ---------- acheterAspect ----------

    // Un pseudo inconnu est refusé (401)
    @Test
    void acheterAspect_joueurInconnu_lanceUnauthorized() {
        when(membreRepo.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> service.acheterAspect(2, "inconnu"));
    }

    // Un set qui n'existe pas : 404
    @Test
    void acheterAspect_setInexistant_lanceNotFound() {
        membreExiste(membre(100));
        when(setRepo.findById(9)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.acheterAspect(9, "jean123"));
    }

    // Un set déjà possédé ne peut pas être racheté : 409, la monnaie ne change pas
    @Test
    void acheterAspect_dejaPossede_lanceConflict() {
        SetEntity payant = set(2, 50);
        MembreEntity membre = membre(100);
        membre.addSetPossedes(payant);
        membreExiste(membre);
        when(setRepo.findById(2)).thenReturn(Optional.of(payant));

        assertThrows(ConflictException.class, () -> service.acheterAspect(2, "jean123"));
        assertEquals(100, membre.getMonnaie());
    }

    // Pas assez de monnaie : 409, la monnaie ne change pas et le set n'est pas ajouté
    @Test
    void acheterAspect_monnaieInsuffisante_lanceConflict() {
        SetEntity payant = set(2, 50);
        MembreEntity membre = membre(30);
        membreExiste(membre);
        when(setRepo.findById(2)).thenReturn(Optional.of(payant));

        assertThrows(ConflictException.class, () -> service.acheterAspect(2, "jean123"));
        assertEquals(30, membre.getMonnaie());
        assertTrue(membre.getSetsPossedes().isEmpty());
    }

    // Achat réussi : le prix est retiré de la monnaie et le set est ajouté aux sets possédés
    @Test
    void acheterAspect_valide_debiteEtAjouteLeSet() {
        SetEntity payant = set(2, 50);
        MembreEntity membre = membre(100);
        membreExiste(membre);
        when(setRepo.findById(2)).thenReturn(Optional.of(payant));

        service.acheterAspect(2, "jean123");

        assertEquals(50, membre.getMonnaie());
        assertTrue(membre.getSetsPossedes().contains(payant));
    }

    // ---------- definirAspectCourant ----------

    // Un pseudo inconnu est refusé (401)
    @Test
    void definirAspectCourant_joueurInconnu_lanceUnauthorized() {
        when(membreRepo.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> service.definirAspectCourant(2, "inconnu"));
    }

    // Un set qui n'existe pas : 404
    @Test
    void definirAspectCourant_setInexistant_lanceNotFound() {
        membreExiste(membre(100));
        when(setRepo.findById(9)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.definirAspectCourant(9, "jean123"));
    }

    // Un set non possédé ne peut pas devenir le set courant : 409
    @Test
    void definirAspectCourant_nonPossede_lanceConflict() {
        SetEntity payant = set(2, 50);
        membreExiste(membre(100));
        when(setRepo.findById(2)).thenReturn(Optional.of(payant));

        assertThrows(ConflictException.class, () -> service.definirAspectCourant(2, "jean123"));
    }

    // Un set possédé devient le set courant du membre
    @Test
    void definirAspectCourant_possede_devientLeSetCourant() {
        SetEntity payant = set(2, 50);
        MembreEntity membre = membre(100);
        membre.addSetPossedes(payant);
        membreExiste(membre);
        when(setRepo.findById(2)).thenReturn(Optional.of(payant));

        service.definirAspectCourant(2, "jean123");

        assertSame(payant, membre.getSetEntity());
    }
}