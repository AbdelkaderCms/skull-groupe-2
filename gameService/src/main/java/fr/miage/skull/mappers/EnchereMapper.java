package fr.miage.skull.mappers;

import fr.miage.skull.DTOs.CreerEnchereDTO;
import fr.miage.skull.DTOs.EnchereCouranteDTO;
import fr.miage.skull.DTOs.EnchereDTO;
import fr.miage.skull.DTOs.EtatMancheDTO;
import fr.miage.skull.Entities.EnchereEntity;
import fr.miage.skull.Entities.MancheEntity;
import fr.miage.skull.Models.EtatMancheData;
import fr.miage.skull.Models.JoueurPartie;
import org.springframework.stereotype.Component;

@Component
public class EnchereMapper {
    public EnchereEntity toEntity(CreerEnchereDTO dto){
        EnchereEntity enchere = new EnchereEntity(dto.getValeur());
        String membre = dto.getJoueur();
        enchere.setJoueurEntity(new JoueurPartie(membre, 1));
        return enchere;
    }

    public EnchereDTO toDto(EnchereEntity enchere){
        if(enchere==null){
            return null;
        }
        return new EnchereDTO(enchere.getJoueurEntity().getPseudo(), enchere.getValeur());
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
            return new EtatMancheDTO(manche.getId(), manche.getEstEnCours(), "RESOLUTION", toDto(data.getEnchere()), manche.getJoueurEntity());
        }
        return new EtatMancheDTO(manche.getId(), manche.getEstEnCours(), "ENCHERES", toDto(data.getEnchere()), null);
    }
}
