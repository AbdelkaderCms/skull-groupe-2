package fr.miage.skull.Controllers;

import fr.miage.skull.DTOs.HistoriquePartieDTO;
import fr.miage.skull.DTOs.HistoriqueResponseDTO;
import fr.miage.skull.DTOs.ScoreDTO;
import fr.miage.skull.DTOs.ScoresResponseDTO;
import fr.miage.skull.mappers.LadderMapper;
import fr.miage.skull.services.LadderService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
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

    @Operation(summary = "Consulter son historique des 5 dernières parties")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historique"),
        @ApiResponse(responseCode = "204", description = "Aucune partie dans l'historique")
    })
    @GetMapping("/me/historique")
    public ResponseEntity<HistoriqueResponseDTO> consulterHistorique(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(service.consulterHistorique(userDetails.getUsername()));
    }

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