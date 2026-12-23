package fr.miage.skull.services;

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

import fr.miage.skull.Model.AuthRequestData;
import fr.miage.skull.Model.AuthResponseData;
import fr.miage.skull.security.JwtService;

// Test unitaire : connexion au niveau service
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserDetailsService userDetailsService; // encore injecté dans AuthService

    @Mock
    private JwtService jwtService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuthService service;

    // Cas nominal : identifiants valides → JWT
    @Test
    void connecter_valide_renvoieToken() {
        UserDetails user = User.withUsername("moussa")
                .password("Secret12!")
                .roles("MEMBRE")
                .build();

        doReturn(user).when(authentication).getPrincipal();
        doReturn(authentication).when(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));
        doReturn("fake.jwt.token").when(jwtService).generateToken(user);

        AuthResponseData reponse = service.connecter(new AuthRequestData("moussa", "Secret12!"));

        assertEquals("fake.jwt.token", reponse.getToken());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generateToken(user);
    }

    // Mauvais identifiants → BadCredentials, pas de token
    @Test
    void connecter_identifiantsInvalides_leveBadCredentials() {
        doThrow(new BadCredentialsException("Identifiants invalides"))
                .when(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        assertThrows(BadCredentialsException.class,
                () -> service.connecter(new AuthRequestData("moussa", "Faux123!")));

        verify(jwtService, never()).generateToken(any());
    }
}