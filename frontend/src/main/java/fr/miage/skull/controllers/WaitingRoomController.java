package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import java.util.*;

/** Affiche les participants connus et les places libres, les arrivées sont simulées en mode mock. */
public class WaitingRoomController {
    private static CreatedGame selected;
    public static void select(CreatedGame game) {
        selected = game;
    }
    @FXML
    private Label gameId, count, status;
    @FXML
    private ProgressBar progress;
    @FXML
    private TilePane slots;
    @FXML
    private Button simulate, start, leave;
    private final List<String> participants = new ArrayList<>();
    private CreatedGame game;
    @FXML
    private void initialize() {
        // Consomme la partie transmise par la vue précédente.
        game = selected;
        selected = null;
        if (game == null) {
            status.setText("Aucune partie sélectionnée.");
            simulate.setDisable(true);
            leave.setDisable(true);
            return;
        }
        participants.addAll(game.pseudoJoueurs());
        // Place le joueur courant en premier, puis trie les autres pseudos.
        participants.sort(Comparator.comparing((String p) -> !p.equals(AppConfig.pseudo())).thenComparing(Comparator.naturalOrder()));
        gameId.setText(String.valueOf(game.id()));
        // En API, seul l’état initial est connu : aucun faux participant ni départ local.
        simulate.setVisible(!AppConfig.API_MODE);
        simulate.setManaged(!AppConfig.API_MODE);
        leave.setDisable(AppConfig.API_MODE);
        render();
    }
    private void render() {
        slots.getChildren().clear();
        for (int i = 0; i < game.nbJoueurs(); i++) {
            boolean occupied = i < participants.size();
            String name = occupied ? participants.get(i) : "En attente…";
            var label = new Label(name);
            label.setWrapText(true);
            label.getStyleClass().add("history-player-name");
            var caption = new Label(!occupied ? "Place libre" : name.equals(AppConfig.pseudo()) ? "Vous" : "Participant");
            caption.getStyleClass().add("history-caption");
            var slot = new VBox(8, label, caption);
            slot.setAlignment(Pos.CENTER);
            slot.getStyleClass().add("lobby-slot");
            slots.getChildren().add(slot);
        }
        count.setText(participants.size() + " / " + game.nbJoueurs());
        progress.setProgress((double) participants.size() / game.nbJoueurs());
        boolean full = participants.size() >= game.nbJoueurs();
        simulate.setDisable(full || AppConfig.API_MODE);
        // Le lancement réel attend l’interface de jeu et le contrat backend.
        start.setDisable(true);
        status.setText(AppConfig.API_MODE ? "État initial reçu du serveur. Actualisation et départ non disponibles." : full ? "Salle complète (simulation). Interface de jeu à venir." : "En attente des joueurs — simulation locale.");
    }
    @FXML
    private void simulateArrival() {
        if (game == null || AppConfig.API_MODE || participants.size() >= game.nbJoueurs()) return;
        int n = 1;
        while (participants.contains("Joueur simulé " + n)) n++;
        participants.add("Joueur simulé " + n);
        render();
    }
    @FXML
    private void copyId() {
        if (game == null) return;
        var content = new ClipboardContent();
        content.putString(String.valueOf(game.id()));
        Clipboard.getSystemClipboard().setContent(content);
    }
    @FXML
    private void leave() {
        if (!AppConfig.API_MODE) NavigationManager.go("menu");
    }
}
