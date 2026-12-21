package fr.miage.skull.mappers;

import fr.miage.skull.DTOs.JoueurResponseDTO;
import fr.miage.skull.DTOs.PartieResponseDTO;
import fr.miage.skull.Entities.PartieEntity;
import fr.miage.skull.Models.JoueurPartie;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PartieResponseMapper {
    public PartieResponseDTO toDto(PartieEntity entity){
        if(entity==null){
            return null;
        }
        List<JoueurPartie> joueurListe= entity.getJoueurs();
        List<JoueurResponseDTO> joueurListeResponse = new ArrayList<>();
        for (JoueurPartie joueur : joueurListe) {
            joueurListeResponse.add(new JoueurResponseDTO(joueur.getPseudo(), !entity.getJoueursIA().contains(joueur.getPseudo())));
        }
        return new PartieResponseDTO(entity.getId(),joueurListeResponse,entity.getNbJoueurs(), entity.getJoueursIA().size());
    }

    public List<PartieResponseDTO> toDto(List<PartieEntity> entities){
        return entities.stream().map(this::toDto).toList();
    }
}
