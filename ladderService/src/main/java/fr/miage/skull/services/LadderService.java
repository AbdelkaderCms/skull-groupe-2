package fr.miage.skull.services;

import fr.miage.skull.DTOs.HistoriqueResponseDTO;
import fr.miage.skull.DTOs.MembreDetailResponseDTO;
import fr.miage.skull.DTOs.PartieGagnerDTO;
import fr.miage.skull.Models.ScoreData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

// Service du Ladder : historique des parties et tableau des scores
@Service
public class LadderService {

    private WebClient webClientGame;
    private WebClient webClientPlayer;
    public LadderService(WebClient.Builder builder, @Value("${player-service.url}") String playerServiceUrl, @Value("${game-service.url}") String gameServiceUrl) {
        this.webClientPlayer = builder
                .baseUrl(playerServiceUrl)
                .build();
        this.webClientGame = builder
                .baseUrl(gameServiceUrl)
                .build();
    }

    // Retourne les 5 dernières parties du joueur (liste vide s'il n'en a aucune ou si le pseudo est inconnu)
    public HistoriqueResponseDTO consulterHistorique(String pseudo) {
            return webClientGame.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/game/internal/historique/" + pseudo)
                            .build())
                    .retrieve()
                    .bodyToMono(HistoriqueResponseDTO.class)
                    .block();
    }

    // Retourne les membres classés du plus de points au moins de points, avec leur nombre de victoires
    public List<ScoreData> consulterScores() {
        List<ScoreData> scores = new ArrayList<>();
        //TODO faire appel a playerService et game service
        List<MembreDetailResponseDTO> membres = webClientPlayer.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/internal/membres")
                        .build())
                .retrieve()
                .bodyToFlux(MembreDetailResponseDTO.class)
                .collectList()
                .block();
        for (MembreDetailResponseDTO membre : membres) {
            PartieGagnerDTO nbVictoires = webClientGame.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path("/api/game/internal/parties/membres/" + membre.getPseudo() + "/gagne")
                                    .build())
                            .retrieve()
                            .bodyToMono(PartieGagnerDTO.class)
                            .block();
            scores.add(new ScoreData(membre.getPseudo(), membre.getPoints(), nbVictoires.getGagne()));
        }
        return scores;
    }
}