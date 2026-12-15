package skull.DTOs.NotificationDTOs;

public class GagnantNotificationDTO {
    String pseudo;
    Integer pointGagne;

    public GagnantNotificationDTO(String pseudo, Integer pointGagne){
        this.pseudo=pseudo;
        this.pointGagne = pointGagne;
    }
}
