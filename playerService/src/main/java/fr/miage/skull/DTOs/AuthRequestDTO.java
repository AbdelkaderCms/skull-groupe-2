package fr.miage.skull.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Modèle de données envoyée par le client pour la connexion")
public class AuthRequestDTO {
    @NotBlank(message="Le pseudo ne peut pas être vide")
    private String pseudo;
    @NotBlank(message="Le mot de passe ne peut pas être vide")
    private String mdp;

    public String getPseudo() {
        return pseudo;
    }

    public String getMdp() {
        return mdp;
    }
}
