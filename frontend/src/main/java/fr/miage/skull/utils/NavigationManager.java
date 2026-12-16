package fr.miage.skull.utils;

import fr.miage.skull.MainApp;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Centralise les changements de vue en conservant la même fenêtre JavaFX.
 */
public final class NavigationManager {

    private static Stage fenetre;

    public static void initialiser(Stage fenetre) {
        NavigationManager.fenetre = fenetre;
    }

    public static void aller(String vue) {
        try {
            Parent racine = FXMLLoader.load(MainApp.class.getResource("/views/" + vue + ".fxml"));
            // La scène et sa feuille de style sont créées une seule fois ; ensuite seul le contenu change.
            if (fenetre.getScene() == null) {
                Scene scene = new Scene(racine, 1100, 780);
                scene.getStylesheets().add(MainApp.class.getResource("/css/style.css").toExternalForm());
                fenetre.setScene(scene);
            } else {
                fenetre.getScene().setRoot(racine);
            }
            fenetre.setTitle("Skull - " + vue);
        } catch (java.io.IOException evenement) {
            throw new IllegalStateException("Vue inaccessible : " + vue, evenement);
        }
    }
}
