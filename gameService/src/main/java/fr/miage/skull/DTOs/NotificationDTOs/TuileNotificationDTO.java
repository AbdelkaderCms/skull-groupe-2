package fr.miage.skull.DTOs.NotificationDTOs;

public class TuileNotificationDTO {
    String pseudo;
    Integer tuileId;

    public TuileNotificationDTO(String pseudo, Integer tuileId){
        this.pseudo = pseudo;
        this.tuileId = tuileId;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Integer getTuileId() {
        return tuileId;
    }
}
