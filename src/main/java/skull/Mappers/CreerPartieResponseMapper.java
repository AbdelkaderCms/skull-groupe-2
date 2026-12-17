package skull.Mappers;

import skull.DTOs.CreerPartieResponseDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.PartieEntity;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class CreerPartieResponseMapper {
    public CreerPartieResponseDTO toDto(PartieEntity entity){
        if(entity==null){
            return null;
        }
        List<JoueurEntity> joueurListe= entity.getJoueurs();
        Set<String> nomsListe = new HashSet<>();
        for (JoueurEntity joueur : joueurListe) {
            nomsListe.add(joueur.getPseudo());
        }
        return new CreerPartieResponseDTO(entity.getId(), nomsListe, entity.getNbIA(), entity.getNbJoueurs());
    }
}
