package skull.Controllers;

import skull.DTOs.CreerEnchereDTO;
import skull.DTOs.CreerPartieDTO;
import skull.DTOs.CreerPartieResponseDTO;
import skull.DTOs.EnchereCouranteDTO;
import skull.DTOs.EtatMancheDTO;
import skull.DTOs.RevelationDTO;
import skull.Mappers.CreerPartieResponseMapper;
import skull.Mappers.EnchereMapper;
import skull.Mappers.RevelationMapper;
import skull.Services.GameService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/game")
@Tag(name="Game",description="Api de gestion d'une partie de skull")
public class GameController {
    private final GameService service;
    private final CreerPartieResponseMapper mapper;
    private final EnchereMapper enchereMapper;
    private final RevelationMapper revelationMapper;
    public GameController(GameService service,CreerPartieResponseMapper mapper,EnchereMapper enchereMapper,RevelationMapper revelationMapper){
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
    public ResponseEntity<CreerPartieResponseDTO> creerPartie(@RequestBody CreerPartieDTO dto,@RequestParam String pseudo){
        CreerPartieResponseDTO responseDto=mapper.toDto(service.creePartie(dto,pseudo));
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }
    //Rejoindre une partie
    @Operation(summary="Rejoindre une partie")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Partie rejointe"),
        @ApiResponse(responseCode = "409", description = "Partie en cours ou partie complète")
    })
    @PatchMapping("/parties/{partieId}/joueur")
    public ResponseEntity<Void> rejoindrePartie(@PathVariable Long partieId, @RequestParam String pseudo){
        this.service.rejoindrePartie(partieId, pseudo);
        return ResponseEntity.noContent().build();
    }

    //Consulter l'enchère courante
    @Operation(summary="Consulter l'enchère en cours et l'enchère minimale possible")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "404", description = "Manche introuvable")
    })
    @GetMapping("/parties/{partieId}/manches/{mancheId}/encheres/courante")
    public ResponseEntity<EnchereCouranteDTO> consulterEnchereCourante(@PathVariable Long partieId, @PathVariable Integer mancheId){
        EnchereCouranteDTO dto = enchereMapper.toEnchereCouranteDto(service.consulterEnchereCourante(partieId, mancheId));
        return ResponseEntity.ok().body(dto);
    }

    //Enchérir
    @Operation(summary="Enchérir ou surenchérir")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Enchère enregistrée"),
        @ApiResponse(responseCode = "404", description = "Partie ou manche introuvable"),
        @ApiResponse(responseCode = "409", description = "Enchère impossible")
    })
    @PostMapping("/parties/{partieId}/manches/{mancheId}/encheres")
    public ResponseEntity<EtatMancheDTO> encherir(@PathVariable Long partieId, @PathVariable Integer mancheId,
                                                  @RequestParam String pseudo, @RequestBody CreerEnchereDTO dto){
        EtatMancheDTO etat = enchereMapper.toDto(service.encherir(partieId, mancheId, pseudo, enchereMapper.toEntity(dto)));
        return ResponseEntity.ok().body(etat);
    }
    //Poser une tuile
    @Operation(summary="Le joueur pose une tuile")
    @ApiResponses({
            @ApiResponse(responseCode = "400",description ="Id tuile invalide"),
            @ApiResponse(responseCode = "201", description="Tuile posée"),
            @ApiResponse(responseCode = "404", description = "Manche ou partie introuvable"),
            @ApiResponse(responseCode = "403", description="Ce n'est pas le tour du joueur:Enchère en cours"),
            @ApiResponse(responseCode = "409", description="Tuile perdue ou déjà posée")
    })
    @PostMapping("parties/{partieId}/tuiles")
    public ResponseEntity<Void> poserUneTuile(@RequestParam Integer tuileId, @RequestParam String pseudo,@PathVariable Long partieId){
        service.poserUneTuile(tuileId, pseudo, partieId);
        return ResponseEntity.ok().build();
    }
    // Révéler une tuile
    @Operation(summary="Révéler la prochaine tuile pendant la résolution du défi")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tuile révélée"),
        @ApiResponse(responseCode = "404", description = "Partie ou manche introuvable"),
        @ApiResponse(responseCode = "409", description = "Révélation impossible ou plus de tuile à révéler")
    })
    @PostMapping("/parties/{partieId}/manches/{mancheId}/revelations")
    public ResponseEntity<RevelationDTO> revelerTuile(@PathVariable Long partieId, @PathVariable Integer mancheId,
                                                      @RequestParam String pseudo, @RequestParam String revelerJoueur){
        RevelationDTO revelation = revelationMapper.toDto(service.revelerTuile(partieId, mancheId, pseudo, revelerJoueur));
        return ResponseEntity.ok().body(revelation);
    }
    //Passer son tour
    @Operation(summary="Le joueur passe son tour")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description="Le joueur a passé son tour"),
            @ApiResponse(responseCode = "404", description = "Manche ou partie introuvable"),
            @ApiResponse(responseCode = "403", description="Ce n'est pas le tour du joueur/aucune enchère en cours")
    })
    @PostMapping("/parties/{partieId}/passerTour")
    public ResponseEntity<Void> passerSonTour(@RequestParam String pseudo, @PathVariable Long partieId){
        service.passerSonTour(pseudo, partieId);
        return ResponseEntity.ok().build();
    }
    //Quitter une partie en cours
    @Operation(summary="Quitter une partie")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Partie quittée"),
        @ApiResponse(responseCode = "403", description = "Accès Interdit"),
        @ApiResponse(responseCode = "404", description = "Joueur inexistant")
    })
    @PatchMapping("/{partieId}/joueurs/{joueurId}")
    public ResponseEntity<Void> quitterPartie(@PathVariable Long partieId, @PathVariable Long joueurId, @RequestParam String pseudo){
        this.service.quitterPartie(partieId, joueurId, pseudo);
        return ResponseEntity.noContent().build();
    }
}
