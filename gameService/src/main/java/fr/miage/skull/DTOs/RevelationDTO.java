package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class RevelationDTO {
    @Schema(description="Tuile révélée", accessMode=Schema.AccessMode.READ_ONLY)
    private TuileDTO tuile;
    @Schema(description="Set de la tuile révélée", accessMode=Schema.AccessMode.READ_ONLY)
    private Integer set;
    @Schema(description="Avancement du défi", accessMode=Schema.AccessMode.READ_ONLY)
    private DefiDTO defi;

    public RevelationDTO(TuileDTO tuile, Integer set, DefiDTO defi){
        this.tuile=tuile;
        this.set=set;
        this.defi=defi;
    }

    public TuileDTO getTuile() {
        return tuile;
    }

    public void setTuile(TuileDTO tuile) {
        this.tuile = tuile;
    }

    public Integer getSet() {
        return set;
    }

    public void setSet(Integer set) {
        this.set = set;
    }

    public DefiDTO getDefi() {
        return defi;
    }

    public void setDefi(DefiDTO defi) {
        this.defi = defi;
    }
}
