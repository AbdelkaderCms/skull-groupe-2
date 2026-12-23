package fr.miage.skull.Controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

import fr.miage.skull.DTOs.InscriptionDTO;
import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.mappers.MembreMapper;
import fr.miage.skull.mappers.SignalementMapper;
import fr.miage.skull.services.PlayerService;

// Test unitaire : inscription via PlayerController (POST /api/membres)
// Ce n'est pas AuthController : AuthService ne contient que connecter()
@ExtendWith(MockitoExtension.class)
class InscriptionTest {

    @Mock
    private PlayerService service; // mocké

    @Mock
    private SignalementMapper signalementMapper; // requis par le constructeur de PlayerController

    private PlayerController controller;

    @BeforeEach
    void preparer() {
        // Vrai MembreMapper : le controller transforme InscriptionDTO → MembreEntity
        controller = new PlayerController(service, signalementMapper, new MembreMapper());
    }

    // Fabrique un DTO d'inscription valide
    private InscriptionDTO dto(String pseudo, String mail) {
        InscriptionDTO dto = new InscriptionDTO();
        dto.setPseudo(pseudo);
        dto.setMail(mail);
        dto.setMdp("Secret12!");
        return dto;
    }

    // Cas nominal : inscription OK → 201 Created
    @Test
    void inscription_niveau1_renvoie201() {
        doNothing().when(service).inscription(any(MembreEntity.class));

        ResponseEntity<Void> reponse = controller.inscription(dto("moussa", "moussa@mail.fr"));

        assertEquals(HttpStatus.CREATED, reponse.getStatusCode());
        verify(service).inscription(any(MembreEntity.class));
    }

    // Pseudo déjà utilisé → ConflictException (409 côté API)
    @Test
    void inscription_pseudoDejaPris_leveConflict() {
        doThrow(new ConflictException("Pseudo déjà utilisé"))
                .when(service).inscription(any(MembreEntity.class));

        assertThrows(ConflictException.class,
                () -> controller.inscription(dto("moussa", "moussa@mail.fr")));
    }

    // Email déjà utilisé → ConflictException (409 côté API)
    @Test
    void inscription_emailDejaPris_leveConflict() {
        doThrow(new ConflictException("Email déjà utilisé"))
                .when(service).inscription(any(MembreEntity.class));

        assertThrows(ConflictException.class,
                () -> controller.inscription(dto("moussa", "deja@mail.fr")));
    }
}