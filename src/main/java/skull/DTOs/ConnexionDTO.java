package skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class ConnexionDTO {
    @Schema(description = "Email du membre", example = "jean@mail.fr")
    private String mail;
    @Schema(description = "Mot de passe", example = "Secret12!")
    private String mdp;

    public String getMail() {
        return mail;
    }

    public void setMail(String mail) {
        this.mail = mail;
    }

    public String getMdp() {
        return mdp;
    }

    public void setMdp(String mdp) {
        this.mdp = mdp;
    }
}