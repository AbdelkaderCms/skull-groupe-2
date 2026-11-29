package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

/** Prépare les paramètres de la partie et ouvre la salle d’attente après sa création. */
public class CreateGameController {
    @FXML
    private ComboBox<Integer> players, bots;
    @FXML
    private Label status;
    @FXML
    private Button create;

    @FXML
    private void initialize() {
        players.getItems().addAll(3, 4, 5, 6);
        players.valueProperty().addListener((o, a, b) -> update());
        players.setValue(4);
    }

    private void update() {
        // On réserve au moins une place humaine, celle du créateur.
        bots.getItems().clear();
        for (int i = 0; i < players.getValue(); i++)
            bots.getItems().add(i);
        bots.setValue(0);
    }

    @FXML
    private void create() {
        String pseudo = AppConfig.pseudo();
        if (pseudo.isBlank()) {
            status.setText("Connectez-vous avant cette opération.");
            return;
        }
        int playerCount = players.getValue(), botCount = bots.getValue();
        // Empêche les doubles créations pendant la requête.
        create.setDisable(true);
        players.setDisable(true);
        bots.setDisable(true);
        status.setText("Création");
        Background.run(() -> AppConfig.GAME.create(pseudo, playerCount, botCount), game -> {
                    // Ignore une réponse tardive si le joueur ou la vue a changé.
                    if (!pseudo.equals(AppConfig.pseudo()) || status.getScene() == null) return;
                    WaitingRoomController.select(game);
                    NavigationManager.go("waiting-room");
                },
                error -> {
                    // Une erreur réseau ne garantit pas que le serveur n’a rien créé : pas de nouvelle tentative automatique.
                    status.setText("Création non confirmée : " + error.getMessage() + ". Vérifier avant de réessayer.");
                });
    }
}
