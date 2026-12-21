package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;

public class InscriptionDTO {
    @Schema(description = "Pseudo du membre", example = "jean123")
    private String pseudo;
    @Schema(description = "Email du membre", example = "jean@mail.fr")
    private String mail;
    @Schema(description = "Mot de passe (8 caractères, une majuscule, un caractère spécial)", example = "Secret12!")
    private String mdp;

    public String getPseudo() {
        return pseudo;
    }

    public void setPseudo(String pseudo) {
        this.pseudo = pseudo;
    }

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