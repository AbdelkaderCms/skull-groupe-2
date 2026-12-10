package Services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import DTOs.ConnexionDTO;
import DTOs.ConnexionResponseDTO;
import DTOs.InscriptionDTO;
import Entities.AdminEntity;
import Entities.MembreEntity;
import Exceptions.ConflictException;
import Exceptions.ForbiddenException;
import Exceptions.InvalidPayloadException;
import Exceptions.UnauthorizedException;
import Repositories.AdminRepository;
import Repositories.MembreRepository;

// Tests unitaires de AuthService : les repositories et JwtService sont mockés
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private MembreRepository membreRepo; 

    @Mock
    private AdminRepository adminRepo; 


    @Mock
    private JwtService jwtService; 

    @InjectMocks
    private AuthService service; 

    // Fabrique un DTO d'inscription
    private InscriptionDTO inscription(String pseudo, String mail, String mdp) {
        InscriptionDTO dto = new InscriptionDTO();
        dto.setPseudo(pseudo);
        dto.setMail(mail);
        dto.setMdp(mdp);
        return dto;
    }

    // Fabrique un DTO de connexion
    private ConnexionDTO connexion(String mail, String mdp) {
        ConnexionDTO dto = new ConnexionDTO();
        dto.setMail(mail);
        dto.setMdp(mdp);
        return dto;
    }

    // Fabrique un membre avec un mot de passe déjà haché (comme en base)
    private MembreEntity membre(String mail, String mdp, boolean banni) {
        MembreEntity membre = new MembreEntity();
        membre.setPseudo("moussa");
        membre.setEmail(mail);
        membre.setMdp(new BCryptPasswordEncoder().encode(mdp));
        membre.setEstBanni(banni);
        return membre;
    }

    // 400 si un champ obligatoire manque
    @Test
    void inscriptionChampManquant() {
        assertThrows(InvalidPayloadException.class, () -> service.inscrire(inscription("moussa", null, "Secret12!")));
        verify(membreRepo, never()).save(any()); // rien ne doit être enregistré
    }

    // 400 si le mot de passe ne respecte pas le format (8 car., majuscule, caractère spécial)
    @Test
    void inscriptionMotDePasseInvalide() {
        assertThrows(InvalidPayloadException.class, () -> service.inscrire(inscription("moussa", "moussa@mail.fr", "secret")));
        assertThrows(InvalidPayloadException.class, () -> service.inscrire(inscription("moussa", "moussa@mail.fr", "Secret123")));
        assertThrows(InvalidPayloadException.class, () -> service.inscrire(inscription("moussa", "moussa@mail.fr", "secret12!")));
    }

    // 409 si le pseudo est déjà pris
    @Test
    void inscriptionPseudoDejaUtilise() {
        doReturn(true).when(membreRepo).existsByPseudo("moussa");
        assertThrows(ConflictException.class, () -> service.inscrire(inscription("moussa", "moussa@mail.fr", "Secret12!")));
    }

    // 409 si l'email est déjà pris (indépendamment de la casse)
    @Test
    void inscriptionMailDejaUtilise() {
        doReturn(true).when(membreRepo).existsByEmail("moussa@mail.fr");
        assertThrows(ConflictException.class, () -> service.inscrire(inscription("moussa", "Moussa@Mail.fr", "Secret12!")));
    }

    // Inscription réussie : le mot de passe est haché, points/monnaie à 0, non banni
    @Test
    void inscriptionReussieHacheLeMotDePasse() {
        // Renvoie l'argument reçu par save(), pour inspecter le membre créé
        doAnswer(invocation -> invocation.getArgument(0)).when(membreRepo).save(any(MembreEntity.class));

        MembreEntity cree = service.inscrire(inscription("moussa", "moussa@mail.fr", "Secret12!"));

        assertEquals("moussa", cree.getPseudo());
        assertEquals("moussa@mail.fr", cree.getEmail());
        assertNotEquals("Secret12!", cree.getMdp()); // jamais stocké en clair
        assertTrue(new BCryptPasswordEncoder().matches("Secret12!", cree.getMdp()));
        assertEquals(0, cree.getPoints());
        assertFalse(cree.getEstBanni());
    }

    // 401 si l'email n'existe pas
    @Test
    void connexionMailInconnu() {
        doReturn(Optional.empty()).when(membreRepo).findByEmail("inconnu@mail.fr");
        assertThrows(UnauthorizedException.class, () -> service.connecter(connexion("inconnu@mail.fr", "Secret12!")));
    }

    // 401 si le mot de passe est incorrect
    @Test
    void connexionMauvaisMotDePasse() {
        doReturn(Optional.of(membre("moussa@mail.fr", "Secret12!", false))).when(membreRepo).findByEmail("moussa@mail.fr");
        assertThrows(UnauthorizedException.class, () -> service.connecter(connexion("moussa@mail.fr", "Faux123!")));
    }

    // 403 si le membre est banni
    @Test
    void connexionMembreBanni() {
        doReturn(Optional.of(membre("moussa@mail.fr", "Secret12!", true))).when(membreRepo).findByEmail("moussa@mail.fr");
        assertThrows(ForbiddenException.class, () -> service.connecter(connexion("moussa@mail.fr", "Secret12!")));
    }

    // Connexion membre réussie : pseudo + rôle MEMBRE + token JWT
    @Test
    void connexionReussie() {
        doReturn(Optional.of(membre("moussa@mail.fr", "Secret12!", false))).when(membreRepo).findByEmail("moussa@mail.fr");
        doReturn("fake.jwt.token").when(jwtService).genererToken(any(), any(), any());

        ConnexionResponseDTO reponse = service.connecter(connexion("moussa@mail.fr", "Secret12!"));

        assertEquals("moussa", reponse.getPseudo());
        assertEquals("MEMBRE", reponse.getRole());
        assertEquals("fake.jwt.token", reponse.getToken());
    }

    // Connexion admin réussie : rôle ADMIN + token JWT
    @Test
    void connexionAdmin() {
        AdminEntity admin = new AdminEntity();
        admin.setEmail("admin@skull.fr");
        admin.setMdp(new BCryptPasswordEncoder().encode("Admin123!"));
        doReturn(Optional.of(admin)).when(adminRepo).findById("admin@skull.fr");
        doReturn("fake.jwt.token").when(jwtService).genererToken(any(), any(), any());

        ConnexionResponseDTO reponse = service.connecter(connexion("admin@skull.fr", "Admin123!"));

        assertEquals("ADMIN", reponse.getRole());
        assertEquals("fake.jwt.token", reponse.getToken());
    }
}