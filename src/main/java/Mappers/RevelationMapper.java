package Mappers;

import DTOs.DefiDTO;
import DTOs.RevelationDTO;
import DTOs.SetDTO;
import DTOs.TuileDTO;
import Entities.PoseTuileEntity;
import Entities.TuileEntity;
import Models.RevelationData;
import org.springframework.stereotype.Component;

@Component
public class RevelationMapper {
    public RevelationDTO toDto(RevelationData data){
        if(data==null){
            return null;
        }
        PoseTuileEntity pose = data.getPose();
        TuileEntity tuile = pose.getTuileEntity();
        TuileDTO tuileDto = new TuileDTO(tuile.getId(), tuile.getType().name(), tuile.getEstCache());
        SetDTO setDto = null;
        if(pose.getMembreEntity().getSetEntity() != null){
            setDto = new SetDTO(pose.getMembreEntity().getSetEntity().getId());
        }
        return new RevelationDTO(tuileDto, setDto, new DefiDTO(data.getObjectif(), data.getFleursRevelees(), data.getStatut()));
    }
}
