package fr.miage.skull.mappers;

import fr.miage.skull.DTOs.SignalementCreeDTO;
import fr.miage.skull.DTOs.SignalementDTO;
import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Entities.SignalementEntity;
import org.springframework.stereotype.Component;

// Mapper des signalements : convertit les entités en DTO
@Component
public class SignalementMapper {

    // Convertit un signalement en ligne de la liste (pseudo du membre signalé + motif)
    public SignalementDTO toDto(SignalementEntity entity) {
        if (entity == null) {
            return null;
        }
        MembreEntity membre = entity.getMembreEntity();
        return new SignalementDTO(entity.getId(), membre.getId(), membre.getPseudo(), entity.getMotif());
    }

    // Convertit un signalement en réponse de création (son identifiant)
    public SignalementCreeDTO toCreeDto(SignalementEntity entity) {
        if (entity == null) {
            return null;
        }
        return new SignalementCreeDTO(entity.getId());
    }
}