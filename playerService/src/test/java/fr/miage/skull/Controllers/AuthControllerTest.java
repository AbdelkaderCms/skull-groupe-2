package fr.miage.skull.Controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import fr.miage.skull.Model.AuthRequestData;
import fr.miage.skull.Model.AuthResponseData;
import fr.miage.skull.services.AuthService;

// Test unitaire : login HTTP
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void preparer() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService)).build();
    }

    // Cas nominal → 200 + Bearer
    @Test
    void connexion_niveau1_renvoie200() throws Exception {
        doReturn(new AuthResponseData("fake.jwt.token"))
                .when(authService).connecter(any(AuthRequestData.class));

        mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pseudo\":\"moussa\",\"mdp\":\"Secret12!\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("Bearer fake.jwt.token"));
    }

    // Identifiants invalides → 401
    @Test
    void connexion_invalide_renvoie401() throws Exception {
        doThrow(new BadCredentialsException("Identifiants invalides"))
                .when(authService).connecter(any(AuthRequestData.class));

        mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pseudo\":\"moussa\",\"mdp\":\"Faux123!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Identifiants invalides"));
    }
}