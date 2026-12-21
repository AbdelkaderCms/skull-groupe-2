package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Données envoyées au client après une connexion réussie (sans le mot de passe)")
public class ConnexionResponseDTO {
    @Schema(description = "Identifiant du membre (null pour l'administrateur)", example = "4", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;
    @Schema(description = "Pseudo du membre, ou email de l'administrateur", example = "moussa", accessMode = Schema.AccessMode.READ_ONLY)
    private String pseudo;
    @Schema(description = "MEMBRE ou ADMIN", example = "MEMBRE", accessMode = Schema.AccessMode.READ_ONLY)
    private String role;
    @Schema(description = "Jeton JWT à envoyer dans Authorization: Bearer ...", accessMode = Schema.AccessMode.READ_ONLY)
    private String token; // jeton d'authentification pour les prochaines requêtes

    public ConnexionResponseDTO(Long id, String pseudo, String role, String token) {
        this.id = id;
        this.pseudo = pseudo;
        this.role = role;
        this.token = token;
    }

    public Long getId() { return id; }
    public String getPseudo() { return pseudo; }
    public String getRole() { return role; }
    public String getToken() { return token; }
}