package skull.Services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import skull.Models.AuthRequestData;
import skull.Models.AuthResponseData;
import skull.Security.JwtService;

// on mocke Spring Security + JwtService, on ne touche pas à la vraie base
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    // Faux AuthenticationManager : on décide si l'auth réussit ou échoue
    @Mock
    private AuthenticationManager authenticationManager;

    // Présent dans le constructeur d'AuthService (même s'il n'est pas utilisé dans connecter)
    @Mock
    private UserDetailsService userDetailsService;

    // Faux JwtService : on contrôle le token renvoyé
    @Mock
    private JwtService jwtService;

    // Faux objet Authentication renvoyé par authenticate(...)
    @Mock
    private Authentication authentication;

    // AuthService réel, avec les mocks injectés automatiquement
    @InjectMocks
    private AuthService service;

    // Cas OK : identifiants valides → un JWT est généré et renvoyé
    @Test
    void connecter_valide_renvoieToken() {
        // Utilisateur Spring Security (équivalent du membre connecté)
        UserDetails user = User.withUsername("moussa")
                .password("Secret12!")
                .roles("MEMBRE")
                .build();

        // authenticate(...) réussit et expose cet utilisateur via getPrincipal()
        doReturn(user).when(authentication).getPrincipal();
        doReturn(authentication).when(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        // Le JwtService renvoie un token fictif
        doReturn("fake.jwt.token").when(jwtService).generateToken(user);

        // Exécution
        AuthResponseData reponse = service.connecter(new AuthRequestData("moussa", "Secret12!"));

        // Vérifications
        assertEquals("fake.jwt.token", reponse.getToken());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generateToken(user);
    }

    // Cas KO : mauvais identifiants → BadCredentialsException, aucun token généré
    @Test
    void connecter_identifiantsInvalides_leveBadCredentials() {
        doThrow(new BadCredentialsException("Identifiants invalides"))
                .when(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        assertThrows(BadCredentialsException.class,
                () -> service.connecter(new AuthRequestData("moussa", "Faux123!")));

        // Pas de JWT si l'authentification a échoué
        verify(jwtService, never()).generateToken(any());
    }
}