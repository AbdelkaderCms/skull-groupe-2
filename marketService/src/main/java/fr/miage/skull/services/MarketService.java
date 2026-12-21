package fr.miage.skull.services;
import fr.miage.skull.DTOs.AjoutSetDTO;
import fr.miage.skull.DTOs.MembreDetailResponseDTO;
import fr.miage.skull.Entities.SetEntity;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.Exceptions.UnauthorizedException;
import fr.miage.skull.Models.SetMarketplaceData;
import fr.miage.skull.repositories.SetRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class MarketService {
    private final SetRepository setRepository;
    private final WebClient webClient;
    public MarketService(SetRepository setRepository, WebClient.Builder builder){
        this.setRepository=setRepository;
        this.webClient = builder
                .baseUrl("http://localhost:8002")
                .build();
    }
    @Transactional
    public List<SetMarketplaceData> consulterMarketplace(String pseudo) throws UnauthorizedException {
        List<SetEntity> sets = setRepository.findAll();
        List<SetMarketplaceData> resultat = new ArrayList<>();
        MembreDetailResponseDTO membre = getMembreDetail(pseudo);
        SetEntity setCourant = setRepository.findById(membre.getSet())
                .orElse(null);
        List<SetEntity> setsPossedes = setRepository.findAllById(membre.getSetsPossedes());

        for (SetEntity set : sets) {
            SetMarketplaceData setMarketplaceData = new SetMarketplaceData(
                    set,
                    setsPossedes.stream().anyMatch(s -> s.getId().equals(set.getId())),
                    set.getId().equals(setCourant.getId())
            );
            resultat.add(setMarketplaceData);
        }

        return resultat;
    }

    @Transactional
    public void acheterAspect(Integer aspectId, String pseudo) throws ConflictException, UnauthorizedException, NotFoundException {
        MembreDetailResponseDTO membre = getMembreDetail(pseudo);
        SetEntity set = setRepository.findById(aspectId)
                .orElseThrow(() -> new NotFoundException("Set inexistant"));
        if(membre.getSetsPossedes().stream().anyMatch(s -> s.equals(set.getId()))){
            throw new ConflictException("Achat impossible:set déjà possédé");
        }
        if(set.getPrix()>membre.getMonnaie()){
            throw new ConflictException("Achat impossible:monnaie manquante");
        }

        ajouterSet(pseudo, new AjoutSetDTO(set.getPrix(), set.getId()));
    }

    @Transactional
    public void definirAspectCourant(Integer aspectId, String pseudo) throws ConflictException, UnauthorizedException, NotFoundException{
        MembreDetailResponseDTO membre = getMembreDetail(pseudo);
        SetEntity set = setRepository.findById(aspectId)
                .orElseThrow(() -> new NotFoundException("Set inexistant"));
        if(membre.getSetsPossedes().stream().noneMatch(s -> s.equals(set.getId()))){
            throw new ConflictException("Set non possédé");
        }
        setSetCourant(pseudo, aspectId);
    }

    private MembreDetailResponseDTO getMembreDetail(String pseudo) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/internal/membres")
                        .queryParam("pseudo", pseudo)
                        .build())
                .retrieve()
                .bodyToMono(MembreDetailResponseDTO.class)
                .block();
    }

    public void ajouterSet(String pseudo, AjoutSetDTO dto) {

        webClient.patch()
                .uri(uriBuilder -> uriBuilder
                        .path("/internal/membres")
                        .queryParam("pseudo", pseudo)
                        .build())
                .bodyValue(dto)
                .retrieve()
                .toBodilessEntity()
                .block();
    }

    private void setSetCourant(String pseudo, Integer id) {
        webClient.patch()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/internal/membres/set/"+id)
                        .queryParam("pseudo", pseudo)
                        .build())
                .retrieve()
                .bodyToMono(MembreDetailResponseDTO.class)
                .block();
    }
}

