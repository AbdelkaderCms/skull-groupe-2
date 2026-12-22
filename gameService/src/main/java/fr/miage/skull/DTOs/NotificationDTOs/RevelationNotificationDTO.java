package fr.miage.skull.DTOs.NotificationDTOs;

public class RevelationNotificationDTO {
    private String pseudo;
    private String pseudoReveler;
    private Integer tuileId;

    public RevelationNotificationDTO(String pseudo, String pseudoReveler, Integer tuile) {
        this.pseudo=pseudo;
        this.pseudoReveler = pseudoReveler;
        this.tuileId=tuile;
    }

    public String getPseudo() {
        return pseudo;
    }

    public String getPseudoReveler() {
        return pseudoReveler;
    }

    public Integer getTuileId() {
        return tuileId;
    }
}
