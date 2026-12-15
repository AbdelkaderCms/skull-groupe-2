package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Contrôleur de la barre de navigation commune aux pages joueur.
 */
public class NavController {
    @FXML
    private Label pieces, points, nom;

    @FXML
    private void initialize() {
        actualiserProfil();
    }

    public void actualiserProfil() {
        var utilisateur = AppConfig.utilisateur();
        if (AppConfig.MODE_API) {
            pieces.setText("◈ —");
            points.setText("◆ —");
            nom.setText(utilisateur.pseudo());
            return;
        }
        // Le solde mock peut évoluer après un achat.
        pieces.setText("◈ " + AppConfig.BOUTIQUE.solde(AppConfig.identiteBoutique(), utilisateur.pieces()));
        points.setText("◆ " + utilisateur.points());
        nom.setText(utilisateur.pseudo());
    }

    @FXML
    private void menu() {
        NavigationManager.aller("menu");
    }

    @FXML
    private void classement() {
        NavigationManager.aller("ranking");
    }

    @FXML
    private void historique() {
        NavigationManager.aller("history");
    }

    @FXML
    private void boutique() {
        NavigationManager.aller("marketplace");
    }

    @FXML
    private void deconnecter() {
        AppConfig.session(null);
        NavigationManager.aller("login");
    }
}
