package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Affiche le set équipé et les accès aux fonctionnalités du jeu.
 */
public class MenuController {
    @FXML
    private Label retourUtilisateur;
    @FXML
    private HBox tuilesEquipees;

    @FXML
    private void initialize() {
        if (AppConfig.MODE_API) {
            retourUtilisateur.setText("Profil et set équipé : données serveur en attente.");
            return;
        }
        tuilesEquipees.getChildren().setAll(TilePreview.creer(
                AppConfig.BOUTIQUE.equipe(AppConfig.identiteBoutique())));
    }

    @FXML
    private void creerPartie() {
        NavigationManager.aller("create-game");
    }

    @FXML
    private void rechercherPartie() {
        NavigationManager.aller("search-game");
    }

    @FXML
    private void enAttente() {
        retourUtilisateur.setText("Cet écran sera ajouté à la prochaine étape.");
    }
}
