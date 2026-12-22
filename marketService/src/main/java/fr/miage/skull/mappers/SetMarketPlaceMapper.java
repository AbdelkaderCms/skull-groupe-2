package fr.miage.skull.mappers;

import fr.miage.skull.DTOs.SetMarketplaceDTO;
import fr.miage.skull.Entities.SetEntity;
import fr.miage.skull.Models.SetMarketplaceData;
import org.springframework.stereotype.Component;

@Component
public class SetMarketPlaceMapper {
    public SetMarketplaceDTO toDto(SetMarketplaceData setMarketplaceData){
        if(setMarketplaceData==null){
            return null;
        }
        SetEntity set = setMarketplaceData.getSet();
        return new SetMarketplaceDTO(set.getId(), set.getPrix(), setMarketplaceData.isPossede(), setMarketplaceData.isCourant());
    }
}
