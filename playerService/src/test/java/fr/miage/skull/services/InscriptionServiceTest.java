package fr.miage.skull.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.repositories.MembreRepository;
import fr.miage.skull.repositories.SignalementRepository;

// Test unitaire : inscription au niveau service (hash, unicité, set 1)
@ExtendWith(MockitoExtension.class)
class InscriptionServiceTest {

    @Mock
    private SignalementRepository signalementRepository;

    @Mock
    private MembreRepository membreRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private PlayerService service; // PlayerService réel, dépendances mockées

    // Fabrique un membre à inscrire
    private MembreEntity membre(String pseudo, String email) {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo(pseudo);
        membre.setEmail(email);
        membre.setMdp("Secret12!");
        return membre;
    }

    // Cas nominal : pseudo et email libres → hash + set 1 + save
    @Test
    void inscription_niveau1_hacheEtSauve() {
        MembreEntity membre = membre("moussa", "moussa@mail.fr");

        doReturn(false).when(membreRepository).existsByPseudo("moussa");
        doReturn(false).when(membreRepository).existsByEmail("moussa@mail.fr");
        doReturn("hash").when(passwordEncoder).encode("Secret12!");

        service.inscription(membre);

        assertEquals("hash", membre.getMdp()); // mot de passe hashé, plus en clair
        assertEquals(1, membre.getSet()); // aspect courant par défaut
        assertTrue(membre.getSetsPossedes().contains(1));
        verify(membreRepository).save(membre);
    }

    // Pseudo déjà pris → 409, aucun enregistrement
    @Test
    void inscription_pseudoDejaPris_leveConflict() {
        MembreEntity membre = membre("moussa", "moussa@mail.fr");
        doReturn(true).when(membreRepository).existsByPseudo("moussa");

        assertThrows(ConflictException.class, () -> service.inscription(membre));
        verify(membreRepository, never()).save(any());
    }

    // Email déjà pris → 409, aucun enregistrement
    @Test
    void inscription_emailDejaPris_leveConflict() {
        MembreEntity membre = membre("moussa", "moussa@mail.fr");
        doReturn(false).when(membreRepository).existsByPseudo("moussa");
        doReturn(true).when(membreRepository).existsByEmail("moussa@mail.fr");

        assertThrows(ConflictException.class, () -> service.inscription(membre));
        verify(membreRepository, never()).save(any());
    }
}