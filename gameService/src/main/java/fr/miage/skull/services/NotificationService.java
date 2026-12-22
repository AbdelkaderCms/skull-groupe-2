package fr.miage.skull.services;

import fr.miage.skull.DTOs.NotificationDTO;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public <T> void notifierPartie(
            Long partieId,
            NotificationDTO<T> notification
    ) {

        messagingTemplate.convertAndSend(
                "/topic/parties/" + partieId,
                notification
        );
    }
}