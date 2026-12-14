package skull.Controllers;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import skull.DTOs.HistoriquePartieDTO;
import skull.DTOs.HistoriqueResponseDTO;
import skull.DTOs.ScoreDTO;
import skull.DTOs.ScoresResponseDTO;
import skull.Mappers.LadderMapper;
import skull.Services.LadderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Controller du Ladder : historique des parties et tableau des scores
@RestController
@RequestMapping("api/membres")
@Tag(name = "Ladder", description = "Historique des parties et tableau des scores")
public class LadderController {

    private final LadderService service;
    private final LadderMapper mapper;

    public LadderController(LadderService service, LadderMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    // GET api/membres/me/historique?pseudo=jean123 : les 5 dernières parties du membre connecté
    // (le pseudo remplace le jeton en attendant la sécurisation)
    @Operation(summary = "Consulter l'historique (5 dernières parties) du membre connecté")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historique trouvé"),
        @ApiResponse(responseCode = "204", description = "Aucune partie dans l'historique")
    })
    @GetMapping("/me/historique")
    public ResponseEntity<HistoriqueResponseDTO> consulterHistorique(@AuthenticationPrincipal UserDetails userDetails) {
        List<HistoriquePartieDTO> parties = service.consulterHistorique(userDetails.getUsername())
                .stream()
                .map(partie -> mapper.toHistoriqueDto(partie, userDetails.getUsername()))
                .toList();
        if (parties.isEmpty()) {
            return ResponseEntity.noContent().build(); // 204 : le diagramme demande "Historique vide"
        }
        return ResponseEntity.ok(new HistoriqueResponseDTO(parties)); // objet {"parties": [...]} 
    }

    // GET api/membres/scores : le classement des membres par points, avec leurs victoires
    @Operation(summary = "Consulter le tableau des scores")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tableau des scores")
    })
    @GetMapping("/scores")
    public ResponseEntity<ScoresResponseDTO> consulterScores() {
        List<ScoreDTO> scores = service.consulterScores()
                .stream()
                .map(mapper::toScoreDto)
                .toList();
        return ResponseEntity.ok(new ScoresResponseDTO(scores)); // objet {"scores": [...]} 
    }
}