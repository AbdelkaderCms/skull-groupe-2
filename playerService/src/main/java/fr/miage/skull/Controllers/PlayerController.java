package fr.miage.skull.Controllers;

import fr.miage.skull.DTOs.*;
import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Entities.SignalementEntity;
import fr.miage.skull.mappers.MembreMapper;
import fr.miage.skull.mappers.SignalementMapper;
import fr.miage.skull.services.PlayerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

// Controller des joueurs : signalements et bannissement
@RestController
@RequestMapping("api")
@Tag(name = "Player", description = "Gestion des joueurs : signalements, bannissement et inscription")
public class PlayerController {

    private final PlayerService service;
    private final SignalementMapper mapper;
    private final MembreMapper membreMapper;

    public PlayerController(PlayerService service, SignalementMapper mapper, MembreMapper membreMapper) {
        this.service = service;
        this.mapper = mapper;
        this.membreMapper = membreMapper;
    }
    @Operation(summary = "S'inscrire")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Joueur inscrit"),
            @ApiResponse(responseCode = "409", description = "Email ou pseudo déjà utilisé")
    })
    @PostMapping("/membres")
    public ResponseEntity<Void> inscription(@RequestBody InscriptionDTO inscriptionDTO){
        service.inscription(membreMapper.toEntity(inscriptionDTO));
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Operation(summary = "Récupérer les informations du joueur")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "donnée récupéré"),
            @ApiResponse(responseCode = "404", description = "Le joueur n'existe pas")
    })
    @GetMapping("membres/me")
    public ResponseEntity<MembreDetailResponseDTO> consulterJoueur(@AuthenticationPrincipal UserDetails user){
        MembreEntity membre = service.consulterJoueur(user.getUsername());
        return ResponseEntity.ok().body(membreMapper.toDto(membre));
    }
    // Signaler un joueur
    @Operation(summary = "Signaler un joueur")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Signalement créé"),
        @ApiResponse(responseCode = "400", description = "Champs invalides"),
        @ApiResponse(responseCode = "404", description = "Joueur signalé introuvable")
    })
    @PostMapping("/signalements")
    public ResponseEntity<SignalementCreeDTO> signalerJoueur(@RequestBody SignalerJoueurDTO dto) {
        SignalementEntity signalement = service.signalerJoueur(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toCreeDto(signalement));
    }

    // Consulter les signalements (administrateur)
    @Operation(summary = "Consulter les signalements")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Liste des signalements")
    })
    @GetMapping("/signalements")
    @PreAuthorize(("hasRole('ADMIN')"))
    public ResponseEntity<List<SignalementDTO>> consulterSignalements() {
        List<SignalementDTO> signalements = service.consulterSignalements()
                .stream()
                .map(mapper::toDto)
                .toList();
        return ResponseEntity.ok(signalements);
    }


    @Operation(summary = "Rejeter un signalement")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Signalement rejeté"),
            @ApiResponse(responseCode = "404", description = "Signalement inexistant")
    })
    @DeleteMapping("/signalements/{id}")
    @PreAuthorize(("hasRole('ADMIN')"))
    public ResponseEntity<Void> rejeterSignalement(@PathVariable Integer id){
        service.rejeterSignalement(id);
        return ResponseEntity.noContent().build();
    }
    // Bannir un membre (administrateur)
    @Operation(summary = "Bannir un membre")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Membre banni"),
        @ApiResponse(responseCode = "400", description = "Requete invalide"),
        @ApiResponse(responseCode = "404", description = "Membre inexistant")
    })
    @PatchMapping("/membres/{id}/banni")
    @PreAuthorize(("hasRole('ADMIN')"))
    public ResponseEntity<Void> bannirMembre(@PathVariable Long id, @RequestBody(required = false) BannirMembreDTO dto) {
        service.bannirMembre(id, dto);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Récupérer les informations du joueur")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "donnée récupéré"),
            @ApiResponse(responseCode = "404", description = "Le joueur n'existe pas")
    })
    @GetMapping("internal/membres/{pseudo}")
    public ResponseEntity<MembreDetailResponseDTO> consulterJoueur(@PathVariable String pseudo){
        MembreEntity membre = service.consulterJoueur(pseudo);
        return ResponseEntity.ok().body(membreMapper.toDto(membre));
    }

    @Operation(summary = "Met a jour le score du joueur")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "donnée récupéré"),
            @ApiResponse(responseCode = "404", description = "Le joueur n'existe pas")
    })
    @PatchMapping("internal/membres/{pseudo}/score")
    public ResponseEntity<Void> updateScore(@PathVariable String pseudo, @RequestBody UpdateScoreDTO update){
        service.updateScore(pseudo, update);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Ajoute un set au membre")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "donnée récupéré"),
            @ApiResponse(responseCode = "404", description = "Le joueur n'existe pas")
    })
    @PatchMapping("internal/membres/{pseudo}/sets")
    public ResponseEntity<Void> ajoutSet(@PathVariable String pseudo, @RequestBody AjoutSetDTO update){
        service.ajoutSet(pseudo, update);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Modifie le set courant du joueur")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "donnée récupéré"),
            @ApiResponse(responseCode = "404", description = "Le joueur n'existe pas")
    })
    @PatchMapping("internal/membres/{pseudo}/set/{id}")
    public ResponseEntity<Void> setSetCourant(@PathVariable String pseudo, @PathVariable Integer id){
        service.setSetCourant(pseudo, id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Récupère les membres dans l'ordre des points")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "donnée récupéré"),
    })
    @GetMapping("internal/membres")
    public ResponseEntity<List<MembreDetailResponseDTO>> getMembresByPoint(){
        List<MembreDetailResponseDTO> membres = service.getMembresByPoints()
                .stream()
                .map(membreMapper::toDto)
                .toList();
        return ResponseEntity.ok().body(membres);
    }
}