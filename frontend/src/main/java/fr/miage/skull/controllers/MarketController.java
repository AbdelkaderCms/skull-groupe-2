package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.MarketSet;
import fr.miage.skull.utils.Background;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Charge le catalogue et gère les actions d’achat et d’équipement disponibles.
 */
public class MarketController {
    @FXML
    private VBox lignes;
    @FXML
    private Label statut;
    @FXML
    private Button actualiser;
    @FXML
    private NavController navigationController;

    @FXML
    private void initialize() {
        charger();
    }

    @FXML
    private void charger() {
        charger("");
    }

    private void charger(String message) {
        String identite = AppConfig.identiteBoutique();
        lignes.getChildren().clear();
        if (identite.isBlank()) {
            statut.setText("Connectez-vous avant cette opération.");
            return;
        }
        actualiser.setDisable(true);
        statut.setText("Chargement…");
        // Le chargement réseau ne doit pas bloquer l’interface.
        Background.executer(() -> AppConfig.BOUTIQUE.lister(identite), ensembles -> {
            for (MarketSet ensemble : ensembles) lignes.getChildren().add(creerLigne(ensemble));
            if (AppConfig.utilisateur() != null && identite.equals(AppConfig.identiteBoutique())) {
                navigationController.actualiserProfil();
            }
            statut.setText(ensembles.isEmpty() ? "Aucun set." : !message.isEmpty() ? message :
                    AppConfig.BOUTIQUE.autoriseModifications() ? "Mode simulation — achats fictifs." : "Mode API — achat et équipement indisponibles.");
            actualiser.setDisable(false);
        }, erreur -> {
            statut.setText("Marketplace inaccessible : " + erreur.getMessage());
            actualiser.setDisable(false);
        });
    }

    private HBox creerLigne(MarketSet ensemble) {
        HBox ligne = new HBox(18);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.getStyleClass().addAll("market-row", ensemble.courant() ? "market-equipped" : "market-standard");
        Label nom = new Label("Set " + ensemble.id());
        nom.setMinWidth(80);
        HBox tuiles = TilePreview.creer(ensemble.id());
        HBox.setHgrow(tuiles, Priority.ALWAYS);
        Label prix = new Label(ensemble.possede() ? "" : "◈ " + ensemble.prix());
        prix.getStyleClass().add("coins");
        prix.setMinWidth(70);
        Button action = new Button(ensemble.courant() ? "✓ Équipé" : ensemble.possede() ? "✓ Équiper" : "Acheter");
        action.getStyleClass().add("market-action");
        // Les actions non prises en charge par le service restent désactivées.
        action.setDisable(ensemble.courant() || !AppConfig.BOUTIQUE.autoriseModifications());
        action.setOnAction(evenement -> modifier(ensemble));
        ligne.getChildren().addAll(nom, tuiles, prix, action);
        return ligne;
    }

    private void modifier(MarketSet ensemble) {
        String identite = AppConfig.identiteBoutique();
        if (!ensemble.possede()) {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                    "Acheter le set " + ensemble.id() + " pour " + ensemble.prix() + " pièces ?",
                    ButtonType.OK, ButtonType.CANCEL);
            if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        }
        try {
            if (ensemble.possede()) AppConfig.BOUTIQUE.equiper(identite, ensemble.id());
            else AppConfig.BOUTIQUE.acheter(identite, ensemble.id());
            charger(ensemble.possede() ? "Set équipé." : "Achat effectué. Tu peux maintenant équiper ce set.");
        } catch (RuntimeException erreur) {
            statut.setText(erreur.getMessage());
        }
    }
}
