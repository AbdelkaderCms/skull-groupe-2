package skull.Mappers;

import skull.DTOs.CreerEnchereDTO;
import skull.DTOs.EnchereCouranteDTO;
import skull.DTOs.EnchereDTO;
import skull.DTOs.EtatMancheDTO;
import skull.Entities.EnchereEntity;
import skull.Entities.MancheEntity;
import skull.Entities.MembreEntity;
import skull.Models.EtatMancheData;
import org.springframework.stereotype.Component;

@Component
public class EnchereMapper {
    public EnchereEntity toEntity(CreerEnchereDTO dto){
        EnchereEntity enchere = new EnchereEntity(dto.getValeur());
        MembreEntity membre = new MembreEntity();
        membre.setId(dto.getJoueurId());
        enchere.setJoueurEntity(membre);
        return enchere;
    }

    public EnchereDTO toDto(EnchereEntity enchere){
        if(enchere==null){
            return null;
        }
        return new EnchereDTO(enchere.getJoueurEntity().getId(), enchere.getValeur());
    }

    public EnchereCouranteDTO toEnchereCouranteDto(EnchereEntity derniere){
        if(derniere==null){
            return new EnchereCouranteDTO(null, 1);
        }
        return new EnchereCouranteDTO(toDto(derniere), derniere.getValeur() + 1);
    }

    public EtatMancheDTO toDto(EtatMancheData data){
        if(data==null){
            return null;
        }
        MancheEntity manche = data.getManche();
        if(manche.getJoueurEntity() != null){
            return new EtatMancheDTO(manche.getId(), manche.getEstEnCours(), "RESOLUTION", toDto(data.getEnchere()), manche.getJoueurEntity().getId());
        }
        return new EtatMancheDTO(manche.getId(), manche.getEstEnCours(), "ENCHERES", toDto(data.getEnchere()), null);
    }
}
