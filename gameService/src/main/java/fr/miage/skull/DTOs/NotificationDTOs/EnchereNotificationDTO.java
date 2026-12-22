package fr.miage.skull.DTOs.NotificationDTOs;

public class EnchereNotificationDTO {
    String pseudo;
    Integer nbEnchere;

    public EnchereNotificationDTO(String pseudo, Integer nbEnchere){
        this.pseudo = pseudo;
        this.nbEnchere = nbEnchere;
    }
    public String getPseudo(){return this.pseudo;}
    public Integer getNbEnchere(){return this.nbEnchere;}

}
