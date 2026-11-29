package Mappers;

import DTOs.CreerEnchereDTO;
import DTOs.EnchereCouranteDTO;
import DTOs.EnchereDTO;
import DTOs.EtatMancheDTO;
import Entities.EnchereEntity;
import Entities.MancheEntity;
import Entities.MembreEntity;
import Models.EtatMancheData;
import org.springframework.stereotype.Component;

@Component
public class EnchereMapper {
    public EnchereEntity toEntity(CreerEnchereDTO dto){
        EnchereEntity enchere = new EnchereEntity(dto.getValeur());
        MembreEntity membre = new MembreEntity();
        membre.setId(dto.getJoueurId());
        enchere.setMembreEntity(membre);
        return enchere;
    }

    public EnchereDTO toDto(EnchereEntity enchere){
        if(enchere==null){
            return null;
        }
        return new EnchereDTO(enchere.getMembreEntity().getId(), enchere.getValeur());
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
            return new EtatMancheDTO(manche.getId(), manche.getEstEnCours(), "RESOLUTION", toDto(data.getEnchere()), null, manche.getJoueurEntity().getId());
        }
        return new EtatMancheDTO(manche.getId(), manche.getEstEnCours(), "ENCHERES", toDto(data.getEnchere()), manche.getJoueurCourant().getId(), null);
    }
}
