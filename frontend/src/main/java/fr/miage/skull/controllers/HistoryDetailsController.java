package fr.miage.skull.controllers;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Présente le résultat d’une partie et le déroulement de ses manches. */
public class HistoryDetailsController {

    private static GameHistory selected;

    public static void select(GameHistory game) {
        selected = game;
    }

    @FXML
    private VBox rows;

    @FXML
    private void initialize() {

        if (selected == null) return;

        // Récapitulatif de la partie
        var summary = new VBox(14);
        summary.getStyleClass().addAll(
                "data-row", "history-card"
        );

        var id = new Label(selected.id());
        id.getStyleClass().add("history-id");

        var result = new Label(
                selected.won() ? "VICTOIRE" : "DÉFAITE"
        );

        result.getStyleClass().add(
                selected.won() ? "history-win" : "history-loss"
        );

        var header = new HBox(
                15,
                information("IDENTIFIANT DE LA PARTIE", id),
                spacer(),
                result
        );

        header.setAlignment(Pos.CENTER_LEFT);

        var winner = new Label(selected.winner());
        winner.getStyleClass().add("history-value");

        var points = new Label("+" + selected.points());
        points.getStyleClass().addAll(
                "points", "history-reward"
        );

        var coins = new Label("+" + selected.coins());
        coins.getStyleClass().addAll(
                "coins", "history-reward"
        );

        var stats = new HBox(
                20,
                information("VAINQUEUR", winner),
                information("POINTS", points),
                information("PIÈCES", coins)
        );

        summary.getChildren().addAll(
                header,
                new Separator(),
                stats
        );

        rows.getChildren().add(summary);

        // Titre de la section des manches
        var sectionTitle = new Label(
                "Déroulement de la partie"
        );
        sectionTitle.getStyleClass().add(
                "round-section-title"
        );

        var count = new Label(
                selected.rounds().size() + " manches"
        );
        count.getStyleClass().add("dark");

        var section = new HBox(
                15, sectionTitle, spacer(), count
        );

        section.setAlignment(Pos.CENTER_LEFT);

        rows.getChildren().add(section);

        // Affichage des différentes manches
        int n = 1;

        for (var round : selected.rounds()) {

            var card = new VBox(12);
            card.getStyleClass().addAll(
                    "data-row", "history-card"
            );

            // Numéro et titre de la manche
            var number = new Label(String.valueOf(n));
            number.getStyleClass().add("round-number");

            var title = new Label("Manche " + n);
            title.getStyleClass().add("round-title");

            // Résultat de la manche
            var status = new Label(
                    round.success() ? "RÉUSSITE" : "ÉCHEC"
            );

            status.getStyleClass().add(
                    round.success()
                            ? "history-win"
                            : "history-loss"
            );

            var roundHeader = new HBox(
                    12, number, title, spacer(), status
            );

            roundHeader.setAlignment(Pos.CENTER_LEFT);

            // Informations de la manche
            var challenger = new Label(round.challenger());
            challenger.getStyleClass().add("history-value");

            var bid = new Label(String.valueOf(round.bid()));
            bid.getStyleClass().add("history-value");

            var lostTile = new Label(round.lostTile());
            lostTile.getStyleClass().add("history-value");

            var details = new HBox(
                    20,
                    information("CHALLENGER", challenger),
                    information("ENCHÈRE", bid),
                    information("TUILE PERDUE", lostTile)
            );

            card.getChildren().addAll(
                    roundHeader,
                    new Separator(),
                    details
            );

            rows.getChildren().add(card);

            n++;
        }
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

        block.setPrefWidth(0);
        block.setMaxWidth(Double.MAX_VALUE);

        value.setWrapText(true);

        HBox.setHgrow(block, Priority.ALWAYS);

        return block;
    }

    @FXML
    private void back() {
        NavigationManager.go("history");
    }
}
