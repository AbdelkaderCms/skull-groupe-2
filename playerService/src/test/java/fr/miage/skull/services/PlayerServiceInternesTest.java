package fr.miage.skull.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import fr.miage.skull.DTOs.AjoutSetDTO;
import fr.miage.skull.DTOs.UpdateScoreDTO;
import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.repositories.MembreRepository;
import fr.miage.skull.repositories.SignalementRepository;

// Tests de PlayerService : inscription, et méthodes utilisées par les autres services (score, aspects, classement).
// Les repositories et l'encodeur de mot de passe sont des mocks, pas de vraie base
@ExtendWith(MockitoExtension.class)
class PlayerServiceInternesTest {

    @Mock
    private SignalementRepository signalementRepo;

    @Mock
    private MembreRepository membreRepo;

    @Mock
    private PasswordEncoder passwordEncoder; // faux encodeur de mot de passe

    @InjectMocks
    private PlayerService service;

    // Fabrique un membre qui s'inscrit
    private MembreEntity nouveauMembre() {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo("jean123");
        membre.setEmail("jean@mail.fr");
        membre.setMdp("Secret12!");
        return membre;
    }

    // Fabrique un membre déjà inscrit avec des points et de la monnaie
    private MembreEntity membreAvecPointsEtMonnaie(int points, int monnaie) {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo("jean123");
        membre.setPoints(points);
        membre.setMonnaie(monnaie);
        return membre;
    }

    // ---------- inscription ----------

    // Inscription valide : le mot de passe est encodé, le membre reçoit l'aspect 1 (possédé et courant), puis il est enregistré
    @Test
    void inscription_valide_encodeLeMotDePasseEtDonneLAspectParDefaut() {
        MembreEntity membre = nouveauMembre();
        when(membreRepo.existsByPseudo("jean123")).thenReturn(false);
        when(membreRepo.existsByEmail("jean@mail.fr")).thenReturn(false);
        when(passwordEncoder.encode("Secret12!")).thenReturn("hash");

        service.inscription(membre);

        assertEquals("hash", membre.getMdp());
        assertEquals(1, membre.getSet());
        assertTrue(membre.getSetsPossedes().contains(1));
        verify(membreRepo).save(membre);
    }

    // Pseudo déjà utilisé : 409, rien n'est enregistré
    @Test
    void inscription_pseudoDejaUtilise_lanceConflict() {
        when(membreRepo.existsByPseudo("jean123")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.inscription(nouveauMembre()));
        verify(membreRepo, never()).save(any(MembreEntity.class));
    }

    // Email déjà utilisé : 409, rien n'est enregistré
    @Test
    void inscription_emailDejaUtilise_lanceConflict() {
        when(membreRepo.existsByPseudo("jean123")).thenReturn(false);
        when(membreRepo.existsByEmail("jean@mail.fr")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.inscription(nouveauMembre()));
        verify(membreRepo, never()).save(any(MembreEntity.class));
    }

    // ---------- updateScore ----------

    // Le score et la monnaie gagnés sont ajoutés à ceux du membre, puis il est enregistré
    @Test
    void updateScore_ajouteLeScoreEtLaMonnaie() {
        MembreEntity membre = membreAvecPointsEtMonnaie(100, 20);
        when(membreRepo.findByPseudo("jean123")).thenReturn(Optional.of(membre));

        service.updateScore("jean123", new UpdateScoreDTO(10, 5));

        assertEquals(110, membre.getPoints());
        assertEquals(25, membre.getMonnaie());
        verify(membreRepo).save(membre);
    }

    // Membre inconnu : 404, rien n'est enregistré
    @Test
    void updateScore_membreInconnu_lanceNotFound() {
        when(membreRepo.findByPseudo("inconnu")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.updateScore("inconnu", new UpdateScoreDTO(10, 5)));
        verify(membreRepo, never()).save(any(MembreEntity.class));
    }

    // ---------- ajoutSet ----------

    // Acheter un aspect : le prix est retiré de la monnaie et l'aspect est ajouté à ceux du membre
    @Test
    void ajoutSet_debiteLePrixEtAjouteLAspect() {
        MembreEntity membre = membreAvecPointsEtMonnaie(0, 100);
        when(membreRepo.findByPseudo("jean123")).thenReturn(Optional.of(membre));

        service.ajoutSet("jean123", new AjoutSetDTO(50, 2));

        assertEquals(50, membre.getMonnaie());
        assertTrue(membre.getSetsPossedes().contains(2));
        verify(membreRepo).save(membre);
    }

    // ---------- setSetCourant ----------

    // Le membre change d'aspect courant
    @Test
    void setSetCourant_changeLAspectCourant() {
        MembreEntity membre = membreAvecPointsEtMonnaie(0, 0);
        when(membreRepo.findByPseudo("jean123")).thenReturn(Optional.of(membre));

        service.setSetCourant("jean123", 3);

        assertEquals(3, membre.getSet());
        verify(membreRepo).save(membre);
    }

    // ---------- getMembresByPoints ----------

    // Le classement est celui du repository : du plus de points au moins de points
    @Test
    void getMembresByPoints_renvoieLeClassementDuRepository() {
        List<MembreEntity> classement = List.of(new MembreEntity(), new MembreEntity());
        when(membreRepo.findAllByOrderByPointsDesc()).thenReturn(classement);

        assertSame(classement, service.getMembresByPoints());
    }
}