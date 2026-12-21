import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import skull.Security.JwtAuthenticationFilter;
import skull.Security.JwtService;

// Test unitaire : "déconnexion" côté serveur = plus de JWT valide
// Il n'existe pas de POST /api/logout : l'API est stateless
@ExtendWith(MockitoExtension.class)
class DeconnexionTest {

    @Mock
    private JwtService jwtService; // on simule la validité du token

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void preparer() {
        filter = new JwtAuthenticationFilter(jwtService);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    // Cas "déconnecté" : aucune en-tête Authorization → pas d'utilisateur connecté
    @Test
    void sansToken_utilisateurNonAuthentifie() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        // pas de header Authorization

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService, never()).isTokenValid(org.mockito.ArgumentMatchers.any());
    }

    // Token invalide / expiré → on reste déconnecté
    @Test
    void tokenInvalide_utilisateurNonAuthentifie() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token.faux");

        doReturn(false).when(jwtService).isTokenValid("token.faux");

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).isTokenValid("token.faux");
        verify(jwtService, never()).extractUsername("token.faux");
    }

    // Token valide → l'utilisateur est bien reconnu (opposé de la déconnexion)
    @Test
    void tokenValide_utilisateurAuthentifie() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer fake.jwt.token");

        doReturn(true).when(jwtService).isTokenValid("fake.jwt.token");
        doReturn("moussa").when(jwtService).extractUsername("fake.jwt.token");
        doReturn(List.of("ROLE_MEMBRE")).when(jwtService).extractRoles("fake.jwt.token");

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("moussa", auth.getName());
    }

    // En-tête mal formée (pas "Bearer ...") → comme une déconnexion
    @Test
    void headerSansBearer_utilisateurNonAuthentifie() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "fake.jwt.token"); // manque "Bearer "

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService, never()).isTokenValid(org.mockito.ArgumentMatchers.any());
    }
}