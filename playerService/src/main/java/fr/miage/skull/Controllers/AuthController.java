package fr.miage.skull.Controllers;

import fr.miage.skull.DTOs.AuthRequestDTO;
import fr.miage.skull.Model.AuthRequestData;
import fr.miage.skull.Model.AuthResponseData;
import fr.miage.skull.services.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api")
@Tag(name = "Authentification", description = "Gestion de la connexion d'un joueur")

public class AuthController {

    private final AuthService authService;

    // Injection du service d'authentification
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary= "Se connecter à l'application")
    @ApiResponse(responseCode="401", description="Identifiants invalides", content= @Content)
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