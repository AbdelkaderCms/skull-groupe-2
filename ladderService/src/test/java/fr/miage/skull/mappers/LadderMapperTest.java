package fr.miage.skull.mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import fr.miage.skull.DTOs.ScoreDTO;
import fr.miage.skull.Models.ScoreData;

// Tests de LadderMapper : conversion d'une ligne du tableau des scores en DTO
class LadderMapperTest {

    private final LadderMapper mapper = new LadderMapper();

    // Le pseudo, les points et le nombre de victoires sont recopiés dans le DTO
    @Test
    void toScoreDto_recopieLesChamps() {
        ScoreDTO dto = mapper.toScoreDto(new ScoreData("jean123", 250, 3));

        assertEquals("jean123", dto.getPseudo());
        assertEquals(250, dto.getPoints());
        assertEquals(3L, dto.getNbVictoires());
    }

    // Sans donnée, le mapper renvoie null (et ne plante pas)
    @Test
    void toScoreDto_null_renvoieNull() {
        assertNull(mapper.toScoreDto(null));
    }
}