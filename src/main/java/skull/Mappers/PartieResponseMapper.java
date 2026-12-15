package skull.Mappers;

import skull.DTOs.JoueurResponseDTO;
import skull.DTOs.PartieResponseDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.MembreEntity;
import skull.Entities.PartieEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PartieResponseMapper {
    public PartieResponseDTO toDto(PartieEntity entity){
        if(entity==null){
            return null;
        }
        List<JoueurEntity> joueurListe= entity.getJoueurs();
        List<JoueurResponseDTO> joueurListeResponse = new ArrayList<>();
        for (JoueurEntity joueur : joueurListe) {
            joueurListeResponse.add(new JoueurResponseDTO(joueur.getPseudo(), joueur instanceof MembreEntity, joueur.getId()));
        }
        return new PartieResponseDTO(entity.getId(), joueurListeResponse, entity.getNbIA(), entity.getNbJoueurs());
    }

    public List<PartieResponseDTO> toDto(List<PartieEntity> entities){
        return entities.stream().map(entity -> toDto(entity)).toList();
    }
}
