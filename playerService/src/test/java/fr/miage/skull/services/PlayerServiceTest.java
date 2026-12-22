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

import fr.miage.skull.DTOs.BannirMembreDTO;
import fr.miage.skull.DTOs.SignalerJoueurDTO;
import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Entities.SignalementEntity;
import fr.miage.skull.Exceptions.InvalidPayloadException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.repositories.MembreRepository;
import fr.miage.skull.repositories.SignalementRepository;

// Tests de PlayerService : les repositories sont des mocks, pas de vraie base
@ExtendWith(MockitoExtension.class)
class PlayerServiceTest {

    @Mock
    private SignalementRepository signalementRepo; // faux repository des signalements

    @Mock
    private MembreRepository membreRepo;

    @InjectMocks
    private PlayerService service;

    // Fabrique un DTO de signalement (le joueur signalé est désigné par son pseudo)
    private SignalerJoueurDTO signalement(String pseudo, String motif, String description) {
        SignalerJoueurDTO dto = new SignalerJoueurDTO();
        dto.setPseudoJoueurSignale(pseudo);
        dto.setMotif(motif);
        dto.setDescription(description);
        return dto;
    }

    // Fabrique un DTO de bannissement
    private BannirMembreDTO bannissement(Boolean estBanni) {
        BannirMembreDTO dto = new BannirMembreDTO();
        dto.setEstBanni(estBanni);
        return dto;
    }

    // Teste qu'un signalement valide est enregistré avec le bon motif, la bonne description et le bon membre
    @Test
    void signalerJoueur_valide_enregistreLeSignalement() {
        MembreEntity membre = new MembreEntity();
        when(membreRepo.findByPseudo("jean")).thenReturn(Optional.of(membre));
        when(signalementRepo.save(any(SignalementEntity.class))).thenAnswer(i -> i.getArgument(0));

        SignalementEntity resultat = service.signalerJoueur(signalement("jean", "Triche", "Il connaissait mes tuiles"));

        assertEquals("Triche", resultat.getMotif());
        assertEquals("Il connaissait mes tuiles", resultat.getDescription());
        assertSame(membre, resultat.getMembreEntity());
        verify(signalementRepo).save(any(SignalementEntity.class));
    }

    // Teste que la description est facultative
    @Test
    void signalerJoueur_sansDescription_estAccepte() {
        when(membreRepo.findByPseudo("jean")).thenReturn(Optional.of(new MembreEntity()));
        when(signalementRepo.save(any(SignalementEntity.class))).thenAnswer(i -> i.getArgument(0));

        SignalementEntity resultat = service.signalerJoueur(signalement("jean", "Triche", null));

        assertEquals("Triche", resultat.getMotif());
    }

    // Teste qu'un motif vide est refusé (400) et que rien n'est enregistré
    @Test
    void signalerJoueur_motifVide_lanceInvalidPayload() {
        assertThrows(InvalidPayloadException.class, () -> service.signalerJoueur(signalement("jean", "  ", "x")));
        verify(signalementRepo, never()).save(any(SignalementEntity.class));
    }

    // Teste qu'un pseudo de joueur manquant est refusé (400)
    @Test
    void signalerJoueur_pseudoNull_lanceInvalidPayload() {
        assertThrows(InvalidPayloadException.class, () -> service.signalerJoueur(signalement(null, "Triche", "x")));
        verify(signalementRepo, never()).save(any(SignalementEntity.class));
    }

    // Teste qu'une requête sans corps est refusée (400)
    @Test
    void signalerJoueur_dtoNull_lanceInvalidPayload() {
        assertThrows(InvalidPayloadException.class, () -> service.signalerJoueur(null));
    }

    // Teste qu'un joueur signalé inexistant donne une erreur 404 et que rien n'est enregistré
    @Test
    void signalerJoueur_joueurInconnu_lanceNotFound() {
        when(membreRepo.findByPseudo("inconnu")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.signalerJoueur(signalement("inconnu", "Triche", "x")));
        verify(signalementRepo, never()).save(any(SignalementEntity.class));
    }

    // Teste que la consultation retourne tous les signalements du repository
    @Test
    void consulterSignalements_retourneTousLesSignalements() {
        when(signalementRepo.findAll()).thenReturn(List.of(new SignalementEntity(), new SignalementEntity()));

        assertEquals(2, service.consulterSignalements().size());
    }

    // Teste qu'un membre est banni (estBanni passe à true) et enregistré
    @Test
    void bannirMembre_valide_metEstBanniAVrai() {
        MembreEntity membre = new MembreEntity();
        membre.setEstBanni(false);
        when(membreRepo.findById(7L)).thenReturn(Optional.of(membre));

        service.bannirMembre(7L, bannissement(true));

        assertTrue(membre.getEstBanni());
        verify(membreRepo).save(membre);
    }

    // Teste qu'une demande avec estBanni à false est refusée (400)
    @Test
    void bannirMembre_estBanniFaux_lanceInvalidPayload() {
        assertThrows(InvalidPayloadException.class, () -> service.bannirMembre(7L, bannissement(false)));
        verify(membreRepo, never()).save(any(MembreEntity.class));
    }

    // Teste qu'une demande sans valeur est refusée (400)
    @Test
    void bannirMembre_estBanniAbsent_lanceInvalidPayload() {
        assertThrows(InvalidPayloadException.class, () -> service.bannirMembre(7L, bannissement(null)));
    }

    // Teste qu'une demande sans corps est refusée (400)
    @Test
    void bannirMembre_dtoNull_lanceInvalidPayload() {
        assertThrows(InvalidPayloadException.class, () -> service.bannirMembre(7L, null));
    }

    // Teste qu'un membre inexistant donne une erreur 404 et que rien n'est enregistré
    @Test
    void bannirMembre_membreInconnu_lanceNotFound() {
        when(membreRepo.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.bannirMembre(9L, bannissement(true)));
        verify(membreRepo, never()).save(any(MembreEntity.class));
    }

    // Teste que consulterJoueur retourne le membre trouvé par son pseudo
    @Test
    void consulterJoueur_membreExistant_retourneLeMembre() {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo("jean123");
        when(membreRepo.findByPseudo("jean123")).thenReturn(Optional.of(membre));

        assertSame(membre, service.consulterJoueur("jean123"));
    }

    // Teste que consulterJoueur lance NotFoundException si le pseudo n'existe pas
    @Test
    void consulterJoueur_membreInconnu_lanceNotFound() {
        when(membreRepo.findByPseudo("inconnu")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.consulterJoueur("inconnu"));
    }

    // Teste que rejeterSignalement supprime le signalement trouvé par son identifiant
    @Test
    void rejeterSignalement_existant_leSupprime() {
        SignalementEntity signalement = new SignalementEntity();
        when(signalementRepo.findById(3)).thenReturn(Optional.of(signalement));

        service.rejeterSignalement(3);

        verify(signalementRepo).delete(signalement);
    }

    // Teste que rejeterSignalement lance NotFoundException si le signalement n'existe pas, et ne supprime rien
    @Test
    void rejeterSignalement_inconnu_lanceNotFound() {
        when(signalementRepo.findById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.rejeterSignalement(99));
        verify(signalementRepo, never()).delete(any(SignalementEntity.class));
    }

    // Teste que bannir un membre supprime ses signalements, mais pas ceux des autres membres
    @Test
    void bannirMembre_supprimeLesSignalementsDuMembreBanni() {
        MembreEntity banni = new MembreEntity();
        banni.setId(7L);
        MembreEntity autre = new MembreEntity();
        autre.setId(8L);
        SignalementEntity signalementDuBanni = new SignalementEntity();
        signalementDuBanni.setMembreEntity(banni);
        SignalementEntity signalementDeLAutre = new SignalementEntity();
        signalementDeLAutre.setMembreEntity(autre);
        when(membreRepo.findById(7L)).thenReturn(Optional.of(banni));
        when(signalementRepo.findAll()).thenReturn(List.of(signalementDuBanni, signalementDeLAutre));

        service.bannirMembre(7L, bannissement(true));

        verify(signalementRepo).delete(signalementDuBanni);
        verify(signalementRepo, never()).delete(signalementDeLAutre);
    }
}