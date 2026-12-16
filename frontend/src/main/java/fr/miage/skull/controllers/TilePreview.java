package fr.miage.skull.controllers;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Construit un aperçu provisoire des quatre tuiles d’un set, partagé par le menu et le marketplace.
 */
final class TilePreview {
    private TilePreview() {
    }

    static HBox creer(int id) {
        HBox tuiles = new HBox(18);
        tuiles.setAlignment(Pos.CENTER);
        String[] fleurs = {"♣", "✿", "❀", "✾"};
        String[] couleurs = {"#49632f", "#527b39", "#9b4a57", "#365b83"};
        // Les symboles provisoires sont réutilisés si le catalogue dépasse quatre sets.
        int indice = Math.floorMod(id - 1, fleurs.length);
        for (int i = 0; i < 4; i++) {
            Label tuile = new Label(i == 0 ? "☠" : fleurs[indice]);
            tuile.getStyleClass().add("market-tile");
            tuile.setStyle("-fx-text-fill: " + (i == 0 ? "#382b25" : couleurs[indice]) + ";");
            tuiles.getChildren().add(tuile);
        }
        return tuiles;
    }
}
