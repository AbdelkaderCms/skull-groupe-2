package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

/**
 * Prépare les paramètres de la partie et ouvre la salle d’attente après sa création.
 */
public class CreateGameController {
    @FXML
    private ComboBox<Integer> joueurs, ia;
    @FXML
    private Label statut;
    @FXML
    private Button creer;

    @FXML
    private void initialize() {
        joueurs.getItems().addAll(3, 4, 5, 6);
        joueurs.valueProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> mettreAJour());
        joueurs.setValue(4);
    }

    private void mettreAJour() {
        // On réserve au moins une place humaine, celle du créateur.
        ia.getItems().clear();
        for (int i = 0; i < joueurs.getValue(); i++)
            ia.getItems().add(i);
        ia.setValue(0);
    }

    @FXML
    private void creer() {
        String pseudo = AppConfig.pseudo();
        if (pseudo.isBlank()) {
            statut.setText("Connectez-vous avant cette opération.");
            return;
        }
        int nombreJoueurs = joueurs.getValue(), nombreIA = ia.getValue();
        // Empêche les doubles créations pendant la requête.
        creer.setDisable(true);
        joueurs.setDisable(true);
        ia.setDisable(true);
        statut.setText("Création");
        Background.executer(() -> AppConfig.PARTIE.creer(pseudo, nombreJoueurs, nombreIA), partie -> {
                    // Ignore une réponse tardive si le joueur ou la vue a changé.
                    if (!pseudo.equals(AppConfig.pseudo()) || statut.getScene() == null) return;
                    WaitingRoomController.selectionner(partie);
                    NavigationManager.aller("waiting-room");
                },
                erreur -> {
                    // Une erreur réseau ne garantit pas que le serveur n’a rien créé : pas de nouvelle tentative automatique.
                    statut.setText("Création non confirmée : " + erreur.getMessage() + ". Vérifier avant de réessayer.");
                });
    }
}
