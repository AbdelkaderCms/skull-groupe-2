package fr.miage.skull.DTOs;

public class JoueurResponseDTO {
    private Long id;
    private String pseudo;
    private Boolean estMembre;


    public JoueurResponseDTO(String pseudo, Boolean estMembre, Long id){
        this.id = id;
        this.pseudo = pseudo;
        this.estMembre = estMembre;
    }

    public Long getId() {
        return id;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Boolean getEstMembre() {
        return estMembre;
    }
}
