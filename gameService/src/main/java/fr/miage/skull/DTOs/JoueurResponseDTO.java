package fr.miage.skull.DTOs;

public class JoueurResponseDTO {
    private String pseudo;
    private Boolean estMembre;


    public JoueurResponseDTO(String pseudo, Boolean estMembre){
        this.pseudo = pseudo;
        this.estMembre = estMembre;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Boolean getEstMembre() {
        return estMembre;
    }
}
