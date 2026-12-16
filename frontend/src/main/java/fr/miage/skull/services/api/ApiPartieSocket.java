package fr.miage.skull.services.api;

import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;

import java.net.http.WebSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Connexion STOMP d’une partie sur le WebSocket natif du serveur.
 * Ce client ne traite que les trames texte STOMP et les notifications JSON de Skull.
 */
public final class ApiPartieSocket implements WebSocket.Listener, AutoCloseable {
    public record Notification(String type, JsonNode donnees) {}

    private final ApiClient client;
    private final long idPartie;
    // Les écouteurs sont consultés sur le thread JavaFX : le même abonnement passe de la salle au plateau.
    private Consumer<Notification> reception;
    private Consumer<String> erreur;
    private final List<Notification> notificationsEnAttente = new ArrayList<>();
    private String erreurEnAttente;
    private final CompletableFuture<Void> abonnement = new CompletableFuture<>();
    private final AtomicBoolean fermee = new AtomicBoolean();
    private final StringBuilder tampon = new StringBuilder();
    private volatile WebSocket socket;
    private CompletableFuture<WebSocket> envoiConnect;

    public ApiPartieSocket(ApiClient client, long idPartie) {
        this.client = client;
        this.idPartie = idPartie;
    }

    /** À appeler depuis JavaFX lorsqu'une vue prend en charge la partie. */
    public void ecouter(Consumer<Notification> reception, Consumer<String> erreur) {
        this.reception = reception;
        this.erreur = erreur;
        var notifications = List.copyOf(notificationsEnAttente);
        notificationsEnAttente.clear();
        // Une notification peut déclencher une navigation et changer les écouteurs.
        for (var notification : notifications) this.reception.accept(notification);
        if (erreurEnAttente != null) {
            String message = erreurEnAttente;
            erreurEnAttente = null;
            this.erreur.accept(message);
        }
    }

    public boolean estFermee() {
        return fermee.get();
    }

    private void distribuer(Notification notification) {
        Platform.runLater(() -> {
            if (fermee.get()) return;
            if (reception == null) notificationsEnAttente.add(notification);
            else reception.accept(notification);
        });
    }

    public CompletableFuture<Void> connecter() {
        abonnement.orTimeout(10, TimeUnit.SECONDS).exceptionally(exception -> {
            signalerErreur("Connexion STOMP impossible ou délai dépassé.");
            return null;
        });
        try {
            client.ouvrirWebSocket(this).exceptionally(exception -> {
                signalerErreur("Connexion WebSocket impossible : " + exception.getMessage());
                return null;
            });
        } catch (RuntimeException exception) {
            signalerErreur(exception.getMessage());
        }
        return abonnement;
    }

    @Override
    public void onOpen(WebSocket connexion) {
        socket = connexion;
        if (fermee.get()) {
            connexion.abort();
            return;
        }
        // CONNECT ouvre la session STOMP après l’authentification HTTP du WebSocket.
        envoiConnect = envoyer("CONNECT\naccept-version:1.2\nhost:" + client.hoteServeur() + "\nheart-beat:0,0\n\n");
        connexion.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket connexion, CharSequence morceau, boolean dernier) {
        if (fermee.get()) return null;
        try {
            tampon.append(morceau);
            if (tampon.length() > 262144) throw new IllegalStateException("Trame STOMP trop longue.");
            // Une trame peut être fragmentée ; le caractère nul marque sa fin.
            int fin;
            while ((fin = tampon.indexOf("\0")) >= 0) {
                String trame = tampon.substring(0, fin);
                tampon.delete(0, fin + 1);
                traiter(trame);
            }
            // Les lignes vides entre les trames correspondent notamment aux battements STOMP.
            if (tampon.toString().isBlank()) tampon.setLength(0);
        } catch (Exception exception) {
            signalerErreur("Notification WebSocket invalide : " + exception.getMessage());
        }
        if (!fermee.get()) connexion.request(1);
        return null;
    }

    private void traiter(String trame) throws Exception {
        String texte = trame.stripLeading();
        if (texte.isEmpty()) return;
        // Le corps JSON ne contient pas de caractère nul brut ; les CRLF des en-têtes sont acceptés.
        int separateur = texte.indexOf("\n\n");
        int longueurSeparateur = 2;
        if (separateur < 0) {
            separateur = texte.indexOf("\r\n\r\n");
            longueurSeparateur = 4;
        }
        if (separateur < 0) throw new IllegalStateException("En-têtes STOMP incomplets.");
        String[] entetes = texte.substring(0, separateur).split("\\r?\\n");
        String corps = texte.substring(separateur + longueurSeparateur);

        switch (entetes[0]) {
            case "CONNECTED" -> {
                // Le nom exact de la destination provient de NotificationService du backend.
                envoiConnect.thenCompose(connexion -> envoyer("SUBSCRIBE\nid:partie-" + idPartie
                                + "\ndestination:/topic/parties/" + idPartie + "\nack:auto\n\n"))
                        .thenRun(() -> abonnement.complete(null))
                        .exceptionally(exception -> {
                            signalerErreur("Abonnement STOMP impossible.");
                            return null;
                        });
            }
            case "MESSAGE" -> {
                var json = client.json.readTree(corps);
                if (json == null || !json.path("type").isTextual())
                    throw new IllegalStateException("Le champ type est absent du JSON.");
                distribuer(new Notification(json.path("type").asText(), json.path("donnees")));
            }
            case "ERROR" -> signalerErreur("Le serveur a refusé la session STOMP.");
            default -> { /* Les autres trames n’ont pas d’effet dans la salle d’attente. */ }
        }
    }

    private CompletableFuture<WebSocket> envoyer(String trame) {
        return socket.sendText(trame + "\0", true).whenComplete((connexion, exception) -> {
            if (exception != null) signalerErreur("Envoi STOMP impossible.");
        });
    }

    @Override
    public CompletionStage<?> onClose(WebSocket connexion, int code, String raison) {
        signalerErreur("Connexion WebSocket fermée (code " + code + ").");
        return null;
    }

    @Override
    public void onError(WebSocket connexion, Throwable exception) {
        signalerErreur("Connexion WebSocket interrompue : " + exception.getMessage());
    }

    private void signalerErreur(String message) {
        if (!fermee.compareAndSet(false, true)) return;
        if (socket != null) socket.abort();
        abonnement.completeExceptionally(new IllegalStateException(message));
        Platform.runLater(() -> {
            if (erreur == null) erreurEnAttente = message;
            else erreur.accept(message);
        });
    }

    @Override
    public void close() {
        if (!fermee.compareAndSet(false, true)) return;
        if (socket != null) socket.abort();
        abonnement.cancel(false);
    }
}
