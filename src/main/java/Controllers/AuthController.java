package Controllers;

import DTOs.ConnexionDTO;
import DTOs.ConnexionResponseDTO;
import DTOs.InscriptionDTO;
import Services.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Auth", description = "Inscription et connexion des membres")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    // Inscription
    @Operation(summary = "Créer un compte membre")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Membre créé"),
        @ApiResponse(responseCode = "400", description = "Champ manquant ou mot de passe au mauvais format"),
        @ApiResponse(responseCode = "409", description = "Pseudo ou email déjà utilisé")
    })
    @PostMapping("/membres")
    public ResponseEntity<Void> inscrire(@RequestBody(required = false) InscriptionDTO dto) {
        service.inscrire(dto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // Connexion : renvoie le token dans le corps et dans l'en-tête Authorization (contrat API)
    @Operation(summary = "Se connecter avec son email et son mot de passe")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Connexion réussie"),
        @ApiResponse(responseCode = "400", description = "Champ manquant"),
        @ApiResponse(responseCode = "401", description = "Email ou mot de passe incorrects"),
        @ApiResponse(responseCode = "403", description = "Compte banni")
    })
    @PostMapping("/login")
    public ResponseEntity<ConnexionResponseDTO> connecter(@RequestBody(required = false) ConnexionDTO dto) {
        ConnexionResponseDTO reponse = service.connecter(dto);
        return ResponseEntity.ok()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + reponse.getToken())
                .body(reponse);
    }
}