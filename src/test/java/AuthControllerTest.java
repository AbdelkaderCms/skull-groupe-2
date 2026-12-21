import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import skull.Controllers.AuthController;
import skull.Models.AuthRequestData;
import skull.Models.AuthResponseData;
import skull.Services.AuthService;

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
}