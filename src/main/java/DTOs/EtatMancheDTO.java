package DTOs;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class EtatMancheDTO {
    @Schema(description="Identifiant de la manche", example ="5", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer mancheId;
    @Schema(description="La manche est en cours", example ="true", accessMode=Schema.AccessMode.READ_ONLY)
    private Boolean enCours;
    @Schema(description="Phase de la manche", example ="ENCHERES", accessMode=Schema.AccessMode.READ_ONLY)
    private String phase;
    @Schema(description="Enchère en cours", accessMode=Schema.AccessMode.READ_ONLY)
    private EnchereDTO enchereCourante;
    @Schema(description="Identifiant du joueur dont c'est le tour", example ="4", accessMode=Schema.AccessMode.READ_ONLY)
    private Long joueurCouranteId;
    @Schema(description="Identifiant du challenger", example ="3", accessMode=Schema.AccessMode.READ_ONLY)
    private Long challengerId;

    public EtatMancheDTO(Integer mancheId, Boolean enCours, String phase, EnchereDTO enchereCourante, Long joueurCouranteId, Long challengerId){
        this.mancheId=mancheId;
        this.enCours=enCours;
        this.phase=phase;
        this.enchereCourante=enchereCourante;
        this.joueurCouranteId=joueurCouranteId;
        this.challengerId=challengerId;
    }

    public Integer getMancheId() {
        return mancheId;
    }

    public void setMancheId(Integer mancheId) {
        this.mancheId = mancheId;
    }

    public Boolean getEnCours() {
        return enCours;
    }

    public void setEnCours(Boolean enCours) {
        this.enCours = enCours;
    }

    public String getPhase() {
        return phase;
    }

    public void setPhase(String phase) {
        this.phase = phase;
    }

    public EnchereDTO getEnchereCourante() {
        return enchereCourante;
    }

    public void setEnchereCourante(EnchereDTO enchereCourante) {
        this.enchereCourante = enchereCourante;
    }

    public Long getJoueurCouranteId() {
        return joueurCouranteId;
    }

    public void setJoueurCouranteId(Long joueurCouranteId) {
        this.joueurCouranteId = joueurCouranteId;
    }

    public Long getChallengerId() {
        return challengerId;
    }

    public void setChallengerId(Long challengerId) {
        this.challengerId = challengerId;
    }
}
