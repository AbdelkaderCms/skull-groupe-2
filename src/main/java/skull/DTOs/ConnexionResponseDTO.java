package skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class ConnexionResponseDTO {
    @Schema(description = "Identifiant du membre (null pour l'administrateur)", example = "4", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;
    @Schema(description = "Pseudo du membre, ou email de l'administrateur", example = "jean123", accessMode = Schema.AccessMode.READ_ONLY)
    private String pseudo;
    @Schema(description = "MEMBRE ou ADMIN", example = "MEMBRE", accessMode = Schema.AccessMode.READ_ONLY)
    private String role;

    public ConnexionResponseDTO(Long id, String pseudo, String role) {
        this.id = id;
        this.pseudo = pseudo;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public String getPseudo() {
        return pseudo;
    }

    public String getRole() {
        return role;
    }
}