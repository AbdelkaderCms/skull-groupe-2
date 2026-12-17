package skull.DTOs.NotificationDTOs;

public class GagnantNotificationDTO {
    String pseudo;
    Integer pointGagne;

    public GagnantNotificationDTO(String pseudo, Integer pointGagne){
        this.pseudo=pseudo;
        this.pointGagne = pointGagne;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Integer getPointGagne() {
        return pointGagne;
    }
}
