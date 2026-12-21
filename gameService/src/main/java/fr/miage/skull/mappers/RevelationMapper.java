package fr.miage.skull.mappers;

import fr.miage.skull.DTOs.DefiDTO;
import fr.miage.skull.DTOs.RevelationDTO;
import fr.miage.skull.DTOs.TuileDTO;
import fr.miage.skull.Entities.RevelationEntity;
import fr.miage.skull.Entities.TuileEntity;
import fr.miage.skull.Models.JoueurPartie;
import fr.miage.skull.Models.RevelationData;
import org.springframework.stereotype.Component;

@Component
public class RevelationMapper {
    public RevelationDTO toDto(RevelationData data){
        if(data==null){
            return null;
        }
        RevelationEntity revelation = data.getRevelation();
        TuileEntity tuile = revelation.getTuileEntity();
        TuileDTO tuileDto = new TuileDTO(tuile.getId(), tuile.getType().name(), false);
        JoueurPartie proprietaire = revelation.getJoueurEntity();
        Integer setDto = proprietaire.getSetId();
        return new RevelationDTO(tuileDto, setDto, new DefiDTO(data.getObjectif(), data.getFleursRevelees(), data.getStatut()));
    }
}
