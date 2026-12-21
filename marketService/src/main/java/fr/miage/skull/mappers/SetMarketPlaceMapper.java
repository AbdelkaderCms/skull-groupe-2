package skull.Mappers;

import skull.DTOs.SetMarketplaceDTO;
import skull.Entities.SetEntity;
import skull.Models.SetMarketplaceData;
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
