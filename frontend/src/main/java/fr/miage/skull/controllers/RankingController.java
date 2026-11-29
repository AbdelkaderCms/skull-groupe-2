package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Affiche le classement fourni par le service et met en évidence le joueur connecté. */
public class RankingController {
    @FXML
    private VBox rows;

    @FXML
    private void initialize() {
        addRow("Rang", "Joueur", "Points", "Victoires", "data-header");
        int rank = 1;
        for (var entry : AppConfig.PLAYERS.ranking(AppConfig.user()))
            addRow("#" + rank++, entry.name(), "" + entry.points(), "" + entry.wins(), entry.currentUser() ? "data-selected" : "data-row");
    }

    private void addRow(String rankText, String playerName, String pointsText, String winsText, String style) {
        var row = new HBox(16);
        row.getStyleClass().add(style);

        String[] values = {rankText, playerName, pointsText, winsText};

        for (int i = 0; i < values.length; i++) {
            var label = new Label(values[i]);

            // La couleur des points ne s’applique pas au titre de colonne.
            if (i == 2 && !style.equals("data-header")) {
                label.getStyleClass().add("points");
            }

            label.setMaxWidth(Double.MAX_VALUE);
            label.setPrefWidth(200);
            HBox.setHgrow(label, Priority.ALWAYS);
            row.getChildren().add(label);
        }

        rows.getChildren().add(row);
    }
}
