package skull.Controllers;

import skull.DTOs.AuthRequestDTO;
import skull.Models.AuthRequestData;
import skull.Models.AuthResponseData;
import skull.Services.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api")
public class AuthController {

    private final AuthService authService;

    // Injection du service d'authentification
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<String> connexion(
            @RequestBody AuthRequestDTO authRequestDTO
    ) {
        AuthResponseData responseData = authService.connecter(new AuthRequestData(authRequestDTO.getPseudo(), authRequestDTO.getMdp()));

        String token = "Bearer " + responseData.getToken();

        return ResponseEntity.ok(token);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<String> handleAuthenticationException(
            AuthenticationException e
    ) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body("Identifiants invalides");
    }
}