package fr.miage.skull.DTOs.NotificationDTOs;

public class MancheNotificationDTO {
    String pseudoChallenger;
    Boolean aGagne;
    Integer tuilePerduId;

    public MancheNotificationDTO(String pseudo, Boolean aGagne, Integer tuileId){
        this.pseudoChallenger = pseudo;
        this.aGagne = aGagne;
        this.tuilePerduId = tuileId;
    }

    public Boolean getAGagne() {
        return aGagne;
    }

    public Integer getTuilePerduId() {
        return tuilePerduId;
    }

    public String getPseudoChallenger() {
        return pseudoChallenger;
    }
}
