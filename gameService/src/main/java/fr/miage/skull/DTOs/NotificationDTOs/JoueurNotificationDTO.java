package fr.miage.skull.DTOs.NotificationDTOs;

public class JoueurNotificationDTO {
    String pseudo;

    public JoueurNotificationDTO(String pseudo){
        this.pseudo=pseudo;
    }

    public String getPseudo() {
        return pseudo;
    }
}
