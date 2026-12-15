package skull.Mappers;

import skull.DTOs.DefiDTO;
import skull.DTOs.RevelationDTO;
import skull.DTOs.SetDTO;
import skull.DTOs.TuileDTO;
import skull.Entities.JoueurEntity;
import skull.Entities.RevelationEntity;
import skull.Entities.TuileEntity;
import skull.Models.RevelationData;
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
        JoueurEntity proprietaire = revelation.getJoueurEntity();
        SetDTO setDto = null;
        if(proprietaire.getSetEntity() != null){
            setDto = new SetDTO(proprietaire.getSetEntity().getId());
        }
        return new RevelationDTO(tuileDto, setDto, new DefiDTO(data.getObjectif(), data.getFleursRevelees(), data.getStatut()));
    }
}
