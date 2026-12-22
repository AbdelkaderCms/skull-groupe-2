package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

// Une ligne de GET /signalements (contrat API : membre, message)
public class SignalementDTO {
    @Schema(description = "Identifiant du signalement", example = "3", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer id;
    @Schema(description = "Identifiant du membre signalé", example = "5", accessMode = Schema.AccessMode.READ_ONLY)
    private Long idMembre;
    @Schema(description = "Pseudo du joueur", example = "jean", accessMode = Schema.AccessMode.READ_ONLY)
    private String pseudo;
    @Schema(description = "Motif du signalement", example = "Suspicion de triche", accessMode = Schema.AccessMode.READ_ONLY)
    private String message;

    public SignalementDTO(Integer id, Long idMembre, String pseudo, String message) {
        this.id = id;
        this.idMembre = idMembre;
        this.pseudo = pseudo;
        this.message = message;
    }

    public Integer getId() {
        return id;
    }

    public Long getIdMembre() {
        return idMembre;
    }

    public String getPseudo() {
        return pseudo;
    }

    public String getMessage() {
        return message;
    }
}