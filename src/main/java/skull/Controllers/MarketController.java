package skull.Controllers;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import skull.DTOs.SetMarketplaceDTO;
import skull.Mappers.SetMarketPlaceMapper;
import skull.Models.SetMarketplaceData;
import skull.Services.MarketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("api/market")
@Tag(name="Market",description="Api de gestion du marketplace pour l'achat d'aspects")
public class MarketController {
    private final MarketService service;
    private final SetMarketPlaceMapper mapper;
    public MarketController(MarketService service, SetMarketPlaceMapper mapper){
        this.service=service;
        this.mapper=mapper;
    }

    //Consulter le marketplace
    @Operation(summary="Consulter le marketplace")
    @ApiResponses({
        @ApiResponse(responseCode = "401",description ="Utilisateur non connecté"),
        @ApiResponse(responseCode = "200",description ="OK")
    })
    @GetMapping
    public ResponseEntity<List<SetMarketplaceDTO>> consulterMarketplace(@AuthenticationPrincipal UserDetails userDetails){
        List<SetMarketplaceData> sets = service.consulterMarketplace(userDetails.getUsername());
        List<SetMarketplaceDTO> setsDto = new ArrayList<>(List.of());
        for (SetMarketplaceData set: sets){
            setsDto.add(mapper.toDto(set));
        }

        return ResponseEntity.ok().body(setsDto);
    }

    //Acheter un aspect
    @Operation(summary="acheter un aspect")
    @ApiResponses({
        @ApiResponse(responseCode = "401", description = "Utilisateur non connecté"),
        @ApiResponse(responseCode = "409", description = "Aspect déjà possédé ou solde insuffisant"),
        @ApiResponse(responseCode = "200", description = "Aspect acheté"),
        @ApiResponse(responseCode = "404", description = "Aspect inexistant"),
        @ApiResponse(responseCode = "400", description = "Payload incomplet")
    })
    @PatchMapping
    public ResponseEntity<Void> acheterAspect(@AuthenticationPrincipal UserDetails userDetails, @RequestParam Integer aspectID){
        this.service.acheterAspect(aspectID, userDetails.getUsername());
        return ResponseEntity.ok().build();
    }

    //Définir l'aspect courant
    @Operation(summary="définir l'aspect courant")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Aspect défini"),
            @ApiResponse(responseCode = "401", description = "Utilisateur non connecté"),
            @ApiResponse(responseCode = "404", description = "Aspect inexistant"),
            @ApiResponse(responseCode = "403", description = "Aspect non possédé"),
            @ApiResponse(responseCode = "400", description = "Payload incomplet")


    })
    @PatchMapping("/courant")
    public ResponseEntity<Void> changerAspectCourant(@AuthenticationPrincipal UserDetails userDetails, @RequestParam Integer aspectID){
        this.service.definirAspectCourant(aspectID,userDetails.getUsername());
        return ResponseEntity.ok().build();
    }
}
