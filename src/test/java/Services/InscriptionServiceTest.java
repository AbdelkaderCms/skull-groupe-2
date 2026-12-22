package skull.Services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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

import skull.Entities.MembreEntity;
import skull.Entities.SetEntity;
import skull.Exceptions.ConflictException;
import skull.Repositories.JoueurRepository;
import skull.Repositories.MembreRepository;
import skull.Repositories.SetRepository;
import skull.Repositories.SignalementRepository;

// Test unitaire : inscription au niveau service (hash, unicité, set gratuit)
@ExtendWith(MockitoExtension.class)
class InscriptionServiceTest {

    @Mock
    private SignalementRepository signalementRepository;

    @Mock
    private MembreRepository membreRepository;

    @Mock
    private JoueurRepository joueurRepository;

    @Mock
    private SetRepository setRepository;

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

    // Cas nominal : pseudo et email libres → hash + set à 0 + save
    @Test
    void inscription_niveau1_hacheEtSauve() {
        MembreEntity membre = membre("moussa", "moussa@mail.fr");
        SetEntity setGratuit = new SetEntity(0);

        doReturn(false).when(joueurRepository).existsByPseudo("moussa");
        doReturn(false).when(membreRepository).existsByEmail("moussa@mail.fr");
        doReturn(setGratuit).when(setRepository).getByPrix(0);
        doReturn("hash").when(passwordEncoder).encode("Secret12!");

        service.inscription(membre);

        assertEquals("hash", membre.getMdp()); // mot de passe hashé, plus en clair
        assertSame(setGratuit, membre.getSetEntity());
        assertTrue(membre.getSetsPossedes().contains(setGratuit));
        verify(membreRepository).save(membre);
    }

    // Pseudo déjà pris → 409, aucun enregistrement
    @Test
    void inscription_pseudoDejaPris_leveConflict() {
        MembreEntity membre = membre("moussa", "moussa@mail.fr");
        doReturn(true).when(joueurRepository).existsByPseudo("moussa");

        assertThrows(ConflictException.class, () -> service.inscription(membre));
        verify(membreRepository, never()).save(any());
    }

    // Email déjà pris → 409, aucun enregistrement
    @Test
    void inscription_emailDejaPris_leveConflict() {
        MembreEntity membre = membre("moussa", "moussa@mail.fr");
        doReturn(false).when(joueurRepository).existsByPseudo("moussa");
        doReturn(true).when(membreRepository).existsByEmail("moussa@mail.fr");

        assertThrows(ConflictException.class, () -> service.inscription(membre));
        verify(membreRepository, never()).save(any());
    }
}