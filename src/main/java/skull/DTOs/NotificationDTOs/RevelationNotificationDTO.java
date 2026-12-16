package skull.DTOs.NotificationDTOs;

public class RevelationNotificationDTO {
    private String pseudo;
    private Integer tuileId;

    public RevelationNotificationDTO(String pseudo, Integer tuile) {
        this.pseudo=pseudo;
        this.tuileId=tuile;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Integer getTuileId() {
        return tuileId;
    }
}
