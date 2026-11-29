package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.GameHistory;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.FlowPane;
import javafx.scene.control.Separator;

/** Construit les cartes de l’historique et permet de signaler les autres participants. */
public class HistoryController {
    @FXML
    private VBox rows;

    @FXML
    private void initialize() {
        for (var game : AppConfig.HISTORY.recent(AppConfig.user())) {

            var card = new VBox(14);
            card.getStyleClass().addAll("data-row", "history-card");

            // En-tête : identifiant et résultat
            var id = new Label(game.id());
            id.getStyleClass().add("history-id");

            var result = new Label(game.won() ? "VICTOIRE" : "DÉFAITE");
            result.getStyleClass().add(
                    game.won() ? "history-win" : "history-loss"
            );

            var header = new HBox(
                    15,
                    information("PARTIE", id),
                    spacer(),
                    result
            );

            header.setAlignment(Pos.CENTER_LEFT);

            // Informations principales
            var winner = new Label(game.winner());
            winner.getStyleClass().add("history-value");

            var challenges = new Label(String.valueOf(game.challenges()));
            challenges.getStyleClass().add("history-value");

            var stats = new HBox(
                    20,
                    information("VAINQUEUR", winner),
                    information("DÉFIS RÉUSSIS", challenges)
            );

            // Participants
            var playersTitle = new Label("PARTICIPANTS");
            playersTitle.getStyleClass().add("history-caption");

            var players = new FlowPane();
            players.setHgap(16);
            players.setVgap(10);
            players.setAlignment(Pos.CENTER);

            for (String player : game.players()) {

                var name = new Label(player);
                name.getStyleClass().add("history-player-name");

                var item = new VBox(5);
                item.setAlignment(Pos.CENTER);
                item.getStyleClass().add("history-player");
                item.getChildren().add(name);

                if (!player.equals(AppConfig.user().pseudo())) {

                    var report = new Button("⚑ Signaler");
                    report.getStyleClass().add("history-report");

                    // Le bouton reste dans la mise en page pour éviter un déplacement au survol.
                    report.setVisible(false);

                    item.hoverProperty().addListener(
                            (o, old, v) -> report.setVisible(v)
                    );

                    report.setOnAction(e -> report(game, player));

                    item.getChildren().add(report);

                } else {

                    var you = new Label("Vous");
                    you.getStyleClass().add("history-caption");
                    item.getChildren().add(you);
                }

                players.getChildren().add(item);
            }

            // Récompenses
            var points = new Label("+" + game.points());
            points.getStyleClass().addAll("points", "history-reward");

            var coins = new Label("+" + game.coins());
            coins.getStyleClass().addAll("coins", "history-reward");

            // Bouton de détail
            var detail = new Button("Détail  ›");
            detail.getStyleClass().add("history-detail");

            detail.setOnAction(e -> {
                // Transmet la partie sélectionnée avant le chargement de la vue.
                HistoryDetailsController.select(game);
                NavigationManager.go("history-details");
            });

            var footer = new HBox(
                    20,
                    information("POINTS", points),
                    information("PIÈCES", coins),
                    detail
            );

            footer.setAlignment(Pos.CENTER_LEFT);

            // Assemblage de la carte
            card.getChildren().addAll(
                    header,
                    new Separator(),
                    stats,
                    playersTitle,
                    players,
                    new Separator(),
                    footer
            );

            rows.getChildren().add(card);
        }
    }

    private void report(GameHistory game, String player) {
        var dialog = new TextInputDialog();
        dialog.setTitle("Signalement");
        dialog.setHeaderText("Signaler " + player);
        dialog.setContentText("Motif :");
        // Un motif vide ou une annulation ne crée aucun signalement.
        dialog.showAndWait().filter(s -> !s.isBlank()).ifPresent(s -> {
            AppConfig.HISTORY.report(AppConfig.user(), game.id(), player, s.trim());
            new Alert(Alert.AlertType.INFORMATION, "Signalement enregistré dans le mock.").showAndWait();
        });
    }

    private Region spacer() {
        var space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        return space;
    }

    private VBox information(String title, Label value) {
        var caption = new Label(title);
        caption.getStyleClass().add("history-caption");

        var block = new VBox(4, caption, value);

        block.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(block, Priority.ALWAYS);

        return block;
    }
}
