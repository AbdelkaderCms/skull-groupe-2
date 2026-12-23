package fr.miage.skull.utils;

import fr.miage.skull.models.Tile;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Charge les faces des tuiles par identifiant de set et de tuile.
 * Les images sont partagées, mais chaque composant possède sa propre ImageView.
 */
public final class SpriteTuile {
    private static final Map<String, Image> IMAGES = new HashMap<>();

    private SpriteTuile() {
    }

    public static void appliquer(Labeled composant, Integer setId, Tile tuile, double taille, boolean afficherNom) {
        if (setId == null) return;

        String chemin = "/images/sets/" + setId + "/" + tuile.id() + ".png";
        Image image = IMAGES.computeIfAbsent(chemin, SpriteTuile::charger);
        // Un set sans sprite conserve le symbole générique déjà affiché.
        if (image == null) return;

        ImageView vue = new ImageView(image);
        vue.setFitWidth(taille);
        vue.setFitHeight(taille);
        vue.setPreserveRatio(true);
        vue.setSmooth(true);

        composant.setGraphic(vue);
        composant.setContentDisplay(ContentDisplay.TOP);
        composant.setText(afficherNom ? tuile.nom() : "");
        composant.setAccessibleText(tuile.nom());
        composant.setTooltip(new Tooltip(tuile.nom()));
        composant.getStyleClass().add("sprite-tuile");
    }

    private static Image charger(String chemin) {
        URL ressource = SpriteTuile.class.getResource(chemin);
        if (ressource == null) return null;
        Image image = new Image(ressource.toExternalForm());
        return image.isError() ? null : image;
    }
}
