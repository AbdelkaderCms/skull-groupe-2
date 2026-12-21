package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

// Une partie de l'historique d'un membre (on n'expose que ce qui est utile au front)
public class HistoriquePartieDTO {
    @Schema(description = "Identifiant de la partie", example = "12", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;
    @Schema(description = "Date de la partie", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime date;
    @Schema(description = "Nombre de joueurs dans la partie", example = "4", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer nbJoueurs;
    @Schema(description = "Nombre d'IA dans la partie", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer nbIA;
    @Schema(description = "Pseudos des joueurs et IA de la partie", example = "[\"jean123\",\"AliceIA\"]", accessMode = Schema.AccessMode.READ_ONLY)
    private List<JoueurResponseDTO> joueurs;
    @Schema(description = "Pseudo du gagnant (vide si la partie est en cours)", example = "jean123", accessMode = Schema.AccessMode.READ_ONLY)
    private String pseudoGagnant;
    @Schema(description = "Nombre de défis gagnés par le joueur courant dans cette partie", example = "2", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer nbDefisGagnes;
    @Schema(description = "Nombre de point gagné par le gagnant dans cette partie", example = "100", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer pointsGagne;
    @Schema(description = "Nombre de monnaie gagné par le gagnant dans cette partie", example = "100", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer monnaiesGagne;
    @Schema(description = "Pseudos des joueurs et IA de la partie", accessMode = Schema.AccessMode.READ_ONLY)
    private List<ResultatMancheDTO> manches;

    public HistoriquePartieDTO(Long id, LocalDateTime date, Integer nbJoueurs, Integer nbIA,
                               String pseudoGagnant, List<JoueurResponseDTO> joueurs, Integer nbDefisGagnes, Integer pointsGagne,
                               Integer monnaiesGagne, List<ResultatMancheDTO> manches) {
        this.id = id;
        this.date = date;
        this.nbJoueurs = nbJoueurs;
        this.nbIA = nbIA;
        this.pseudoGagnant = pseudoGagnant;
        this.joueurs = joueurs;
        this.nbDefisGagnes = nbDefisGagnes;
        this.pointsGagne = pointsGagne;
        this.monnaiesGagne = monnaiesGagne;
        this.manches = manches;
    }

    public Long getId() { return id; }
    public LocalDateTime getDate() { return date; }
    public Integer getNbJoueurs() { return nbJoueurs; }
    public Integer getNbIA() { return nbIA; }
    public String getPseudoGagnant() { return pseudoGagnant; }
    public List<JoueurResponseDTO> getJoueurs() { return joueurs; }
    public Integer getNbDefisGagnes() { return nbDefisGagnes; }

    public Integer getMonnaiesGagne() {
        return monnaiesGagne;
    }

    public Integer getPointsGagne() {
        return pointsGagne;
    }

    public List<ResultatMancheDTO> getManches() {
        return manches;
    }
}