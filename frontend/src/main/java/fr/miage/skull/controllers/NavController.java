package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Contrôleur de la barre de navigation commune aux pages joueur. */
public class NavController {
    @FXML
    private Label coins, points, name;

    @FXML
    private void initialize() {
        refreshProfile();
    }

    public void refreshProfile() {
        var user = AppConfig.user();
        // Le solde mock peut évoluer après un achat, contrairement au profil initial.
        coins.setText("◈ " + AppConfig.MARKET.balance(AppConfig.marketIdentity(), user.coins()));
        points.setText("◆ " + user.points());
        name.setText(user.pseudo());
    }

    @FXML
    private void menu() {
        NavigationManager.go("menu");
    }

    @FXML
    private void ranking() {
        NavigationManager.go("ranking");
    }

    @FXML
    private void history() {
        NavigationManager.go("history");
    }

    @FXML
    private void marketplace() {
        NavigationManager.go("marketplace");
    }

    @FXML
    private void logout() {
        AppConfig.session(null);
        NavigationManager.go("login");
    }
}
