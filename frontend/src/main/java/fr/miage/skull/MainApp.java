package fr.miage.skull;

import fr.miage.skull.utils.NavigationManager;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Point d’entrée JavaFX : initialise la fenêtre et affiche la connexion.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage fenetre) {
        NavigationManager.initialiser(fenetre);
        fenetre.setMinWidth(900);
        fenetre.setMinHeight(650);
        NavigationManager.aller("login");
        fenetre.show();
    }

    public static void main(String[] arguments) {
        launch(arguments);
    }
}
