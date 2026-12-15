package skull.Mappers;

import org.springframework.stereotype.Component;
import skull.DTOs.InscriptionDTO;
import skull.DTOs.MembreDetailResponseDTO;
import skull.Entities.MembreEntity;

@Component
public class MembreMapper {
    public MembreEntity toEntity(InscriptionDTO inscriptionDTO){
        MembreEntity membre = new MembreEntity();
        membre.setPseudo(inscriptionDTO.getPseudo());
        //Le mot de passe sera modifier par le service
        membre.setMdp(inscriptionDTO.getMdp());
        membre.setEmail(inscriptionDTO.getMail());
        membre.setMonnaie(0);
        membre.setPoints(0);
        membre.setEstBanni(false);
        membre.setRole("MEMBRE");
        return membre;
    }

    public MembreDetailResponseDTO toDto(MembreEntity membreEntity){
        return new MembreDetailResponseDTO(membreEntity.getId(), membreEntity.getPseudo(), membreEntity.getPoints(), membreEntity.getMonnaie(), membreEntity.getEstBanni());
    }
}
