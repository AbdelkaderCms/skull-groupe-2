package fr.miage.skull.DTOs.NotificationDTOs;

public class GagnantNotificationDTO {
    private final String pseudo;
    private final Integer pointGagne;
    private final Integer monnaiGagne;

    public GagnantNotificationDTO(String pseudo, Integer pointGagne, Integer monnaiGagne){
        this.pseudo=pseudo;
        this.pointGagne = pointGagne;
        this.monnaiGagne = monnaiGagne;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Integer getPointGagne() {
        return pointGagne;
    }

    public Integer getMonnaiGagne() {
        return monnaiGagne;
    }
}
