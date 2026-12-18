package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.Report;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Affiche les demandes de signalement et permet à l’administrateur de les traiter.
 */
public class AdminController {
    @FXML
    private VBox lignes;
    @FXML
    private Label statut;

    private boolean estAutorise() {
        return AppConfig.utilisateur() != null && AppConfig.utilisateur().administrateur();
    }

    @FXML
    private void initialize() {
        actualiser();
    }

    @FXML
    private void actualiser() {
        lignes.getChildren().clear();
        // Ce contrôle local ne remplace pas une autorisation côté serveur.
        if (!estAutorise()) {
            statut.setText("Accès réservé à l'administration.");
            return;
        }
        // Ne pas présenter une liste mock comme les véritables signalements du serveur.
        if (AppConfig.MODE_API) {
            statut.setText("Consultation et traitement des signalements via l'API non intégrés.");
            return;
        }
        var signalements = AppConfig.SIGNALEMENTS.enAttente();
        statut.setText(signalements.isEmpty() ? "Aucun signalement à traiter." : "Signalements à traiter : " + signalements.size());
        for (var signalement : signalements) {
            var nom = new Label(signalement.joueur());
            nom.getStyleClass().add("history-id");
            var legende = new Label("JOUEUR SIGNALÉ");
            legende.getStyleClass().add("history-caption");
            var titreMotif = new Label("MOTIF DU SIGNALEMENT");
            titreMotif.getStyleClass().add("history-caption");
            var motif = new Label(signalement.motif());
            motif.setWrapText(true);
            var rejeter = new Button("Rejeter la demande");
            rejeter.getStyleClass().add("admin-reject");
            var bannir = new Button("Bannir le joueur");
            bannir.getStyleClass().add("admin-ban");
            rejeter.setOnAction(evenement -> traiter(signalement, false));
            bannir.setOnAction(evenement -> traiter(signalement, true));
            var actions = new HBox(12, rejeter, bannir);
            actions.setAlignment(Pos.CENTER_RIGHT);
            var carte = new VBox(10, legende, nom, new Separator(), titreMotif, motif, actions);
            carte.getStyleClass().addAll("data-row", "history-card");
            lignes.getChildren().add(carte);
        }
    }

    private void traiter(Report signalement, boolean bannir) {
        if (!estAutorise()) return;
        // Demande une confirmation avant de modifier les signalements.
        var dialogue = new Alert(Alert.AlertType.CONFIRMATION, bannir ? "Bannir " + signalement.joueur() + " ?" : "Rejeter ce signalement ?", ButtonType.OK, ButtonType.CANCEL);
        if (dialogue.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        if (bannir) AppConfig.SIGNALEMENTS.bannir(signalement.id());
        else AppConfig.SIGNALEMENTS.rejeter(signalement.id());
        actualiser();
    }

    @FXML
    private void deconnecter() {
        AppConfig.session(null);
        NavigationManager.aller("login");
    }
}
