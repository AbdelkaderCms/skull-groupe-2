package Services;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import skull.DTOs.NotificationDTO;
import skull.DTOs.TypeAction;
import skull.Services.NotificationService;

// Tests de NotificationService : le "tuyau" WebSocket est un mock, on vérifie seulement ce qui est envoyé
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate; // faux envoi WebSocket

    @InjectMocks
    private NotificationService service;

    // La notification est envoyée sur le canal de la partie : /topic/parties/{id}
    @Test
    void notifierPartie_envoieSurLeCanalDeLaPartie() {
        NotificationDTO<String> notification = new NotificationDTO<>(TypeAction.ENCHERIR, "donnees");

        service.notifierPartie(5L, notification);

        verify(messagingTemplate).convertAndSend("/topic/parties/5", notification);
    }
}