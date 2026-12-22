package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// Réponse de GET /membres/me/historique : le contrat API attend un objet {"parties": [...]}
public class HistoriqueResponseDTO {
    @Schema(description = "Les 5 dernières parties du joueur, de la plus récente à la plus ancienne", accessMode = Schema.AccessMode.READ_ONLY)
    private List<HistoriquePartieDTO> parties;

    public HistoriqueResponseDTO(List<HistoriquePartieDTO> parties) {
        this.parties = parties;
    }

    public List<HistoriquePartieDTO> getParties() {
        return parties;
    }
}