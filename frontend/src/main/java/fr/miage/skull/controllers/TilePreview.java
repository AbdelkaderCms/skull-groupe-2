package fr.miage.skull.controllers;

import fr.miage.skull.models.Tile;
import fr.miage.skull.utils.SpriteTuile;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Construit un aperçu des quatre tuiles d’un set, partagé par le menu et le marketplace.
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
        for (Tile tuile : Tile.values()) {
            Label face = new Label(tuile == Tile.CRANE ? "☠" : fleurs[indice]);
            face.getStyleClass().add("market-tile");
            SpriteTuile.appliquer(face, id, tuile, 72, true);
            if (face.getGraphic() == null) {
                face.setStyle("-fx-text-fill: " + (tuile == Tile.CRANE ? "#382b25" : couleurs[indice]) + ";");
            }
            tuiles.getChildren().add(face);
        }
        return tuiles;
    }
}
