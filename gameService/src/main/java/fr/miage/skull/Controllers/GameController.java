package fr.miage.skull.Controllers;


import fr.miage.skull.DTOs.*;
import fr.miage.skull.Entities.PartieEntity;
import fr.miage.skull.mappers.EnchereMapper;
import fr.miage.skull.mappers.PartieResponseMapper;
import fr.miage.skull.mappers.RevelationMapper;
import fr.miage.skull.services.GameService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/game")
@Tag(name="Game",description="Gestion d'une partie de skull")
public class GameController {
    private final GameService service;
    private final PartieResponseMapper mapper;
    private final EnchereMapper enchereMapper;
    private final RevelationMapper revelationMapper;
    public GameController(GameService service, PartieResponseMapper mapper, EnchereMapper enchereMapper, RevelationMapper revelationMapper){
        this.service=service;
        this.mapper=mapper;
        this.enchereMapper=enchereMapper;
        this.revelationMapper=revelationMapper;
    }


    //Créer une partie
    @Operation(summary="Créer une nouvelle partie")
    @ApiResponses ({
        @ApiResponse(responseCode = "400",description ="Champs invalides ou manquants"),
        @ApiResponse(responseCode = "201", description="Partie crée")
    })
    @PostMapping
    public ResponseEntity<PartieResponseDTO> creerPartie(@AuthenticationPrincipal UserDetails utilisateur, @RequestBody CreerPartieDTO dto){
        String pseudo = utilisateur.getUsername();
        PartieResponseDTO responseDto=mapper.toDto(service.creePartie(dto,pseudo));
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }
    //Rejoindre une partie
    @Operation(summary="Rejoindre une partie")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Partie rejointe"),
        @ApiResponse(responseCode = "409", description = "Partie en cours ou partie complète")
    })
    @PatchMapping("/parties/{partieId}/joueur")
    public ResponseEntity<Void> rejoindrePartie(@AuthenticationPrincipal UserDetails utilisateur, @PathVariable Long partieId){
        this.service.rejoindrePartie(partieId, utilisateur.getUsername());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary="Consulter toutes les parties en attente")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Partie en attente")
    })
    @GetMapping("/parties")
    public ResponseEntity<List<PartieResponseDTO>> consulterToutesParties(){
        List<PartieEntity> parties = service.consulterToutesParties();
        return ResponseEntity.ok().body(mapper.toDto(parties));
    }

    @Operation(summary="Consulter la partie en attente")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Partie en attente"),
            @ApiResponse(responseCode = "404", description = "Partie introuvable")
    })
    @GetMapping("/parties/{id}")
    public ResponseEntity<PartieResponseDTO> consulterToutesParties(@PathVariable Long id){
        PartieEntity partie = service.consulterPartie(id);
        return ResponseEntity.ok().body(mapper.toDto(partie));
    }

    //Consulter l'enchère courante
    @Operation(summary="Consulter l'enchère en cours et l'enchère minimale possible")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "404", description = "Manche introuvable")
    })
    @GetMapping("/parties/{partieId}/encheres/courante")
    public ResponseEntity<EnchereCouranteDTO> consulterEnchereCourante(@PathVariable Long partieId){
        EnchereCouranteDTO dto = enchereMapper.toEnchereCouranteDto(service.consulterEnchereCourante(partieId));
        return ResponseEntity.ok().body(dto);
    }

    //Enchérir
    @Operation(summary="Enchérir ou surenchérir")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Enchère enregistrée"),
        @ApiResponse(responseCode = "404", description = "Partie ou manche introuvable"),
        @ApiResponse(responseCode = "409", description = "Enchère impossible")
    })
    @PostMapping("/parties/{partieId}/encheres")
    public ResponseEntity<EtatMancheDTO> encherir(@AuthenticationPrincipal UserDetails utilisateur, @PathVariable Long partieId, @RequestBody CreerEnchereDTO dto){
        EtatMancheDTO etat = enchereMapper.toDto(service.encherir(partieId, utilisateur.getUsername(), enchereMapper.toEntity(dto)));
        return ResponseEntity.ok().body(etat);
    }
    //Poser une tuile
    @Operation(summary="Poser une tuile")
    @ApiResponses({
            @ApiResponse(responseCode = "400",description ="Id tuile invalide"),
            @ApiResponse(responseCode = "201", description="Tuile posée"),
            @ApiResponse(responseCode = "404", description = "Manche ou partie introuvable"),
            @ApiResponse(responseCode = "403", description="Ce n'est pas le tour du joueur:Enchère en cours"),
            @ApiResponse(responseCode = "409", description="Tuile perdue ou déjà posée")
    })
    @PostMapping("parties/{partieId}/tuiles")
    public ResponseEntity<Void> poserUneTuile(@AuthenticationPrincipal UserDetails utilisateur, @RequestParam Integer tuileId,@PathVariable Long partieId){
        service.poserUneTuile(tuileId, utilisateur.getUsername(), partieId);
        return ResponseEntity.ok().build();
    }
    // Révéler une tuile
    @Operation(summary="Révéler la prochaine tuile pendant la résolution du défi")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tuile révélée"),
        @ApiResponse(responseCode = "404", description = "Partie ou manche introuvable"),
        @ApiResponse(responseCode = "409", description = "Révélation impossible ou plus de tuile à révéler")
    })
    @PostMapping("/parties/{partieId}/revelations")
    public ResponseEntity<RevelationDTO> revelerTuile(@PathVariable Long partieId,
                                                      @AuthenticationPrincipal UserDetails utilisateur, @RequestParam String revelerJoueur){
        RevelationDTO revelation = revelationMapper.toDto(service.revelerTuile(partieId, utilisateur.getUsername(), revelerJoueur));
        return ResponseEntity.ok().body(revelation);
    }
    //Passer son tour
    @Operation(summary="Passer son tour")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description="Le joueur a passé son tour"),
            @ApiResponse(responseCode = "404", description = "Manche ou partie introuvable"),
            @ApiResponse(responseCode = "403", description="Ce n'est pas le tour du joueur/aucune enchère en cours")
    })
    @PostMapping("/parties/{partieId}/passerTour")
    public ResponseEntity<Void> passerSonTour(@AuthenticationPrincipal UserDetails utilisateur, @PathVariable Long partieId){
        service.passerSonTour(utilisateur.getUsername(), partieId);
        return ResponseEntity.ok().build();
    }
    //Quitter une partie en cours
    @Operation(summary="Quitter une partie")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Partie quittée"),
        @ApiResponse(responseCode = "403", description = "Accès Interdit"),
        @ApiResponse(responseCode = "404", description = "Joueur inexistant")
    })
    @PatchMapping("/{partieId}/quitter")
    public ResponseEntity<Void> quitterPartie(@PathVariable Long partieId,  @AuthenticationPrincipal UserDetails userDetails){
        this.service.quitterPartie(partieId, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Consulter son historique des 5 dernières parties")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historique"),
            @ApiResponse(responseCode = "204", description = "Aucune partie dans l'historique")
    })
    @GetMapping("/internal/historique/{pseudo}")
    public ResponseEntity<HistoriqueResponseDTO> consulterHistorique(@PathVariable String pseudo) {
        List<HistoriquePartieDTO> parties = service.consulterHistorique(pseudo)
                .stream()
                .map(partie -> mapper.toHistoriqueDto(partie, pseudo))
                .toList();
        if (parties.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(new HistoriqueResponseDTO(parties));
    }

    @GetMapping("/internal/parties/membres/{pseudo}/gagne")
    public ResponseEntity<PartieGagnerDTO> partieGagne(@PathVariable String pseudo) {
        long partiesGagne = service.partiesGagner(pseudo);
        return ResponseEntity.ok(new PartieGagnerDTO(partiesGagne));
    }
}
