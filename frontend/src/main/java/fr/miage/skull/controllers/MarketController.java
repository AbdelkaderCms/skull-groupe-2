package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.MarketSet;
import fr.miage.skull.models.User;
import fr.miage.skull.services.api.ApiProfileService;
import java.util.List;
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

    private record Catalogue(List<MarketSet> ensembles, User profil) {}

    private void charger(String message) {
        User utilisateur = AppConfig.utilisateur();
        lignes.getChildren().clear();
        if (utilisateur == null) {
            statut.setText("Connectez-vous avant cette opération.");
            return;
        }
        actualiser.setDisable(true);
        statut.setText("Chargement…");
        Background.executer(() -> {
            User profil = AppConfig.MODE_API
                    ? new ApiProfileService(AppConfig.HTTP_JOUEURS).consulter(utilisateur.administrateur())
                    : utilisateur;
            return new Catalogue(AppConfig.BOUTIQUE.lister(utilisateur.pseudo()), profil);
        }, catalogue -> {
            if (AppConfig.utilisateur() != utilisateur) return;
            if (AppConfig.MODE_API) AppConfig.session(catalogue.profil());
            navigationController.actualiserProfil();
            for (MarketSet ensemble : catalogue.ensembles()) lignes.getChildren().add(creerLigne(ensemble));
            statut.setText(!message.isEmpty() ? message : catalogue.ensembles().isEmpty() ? "Aucun set."
                    : AppConfig.MODE_API ? "" : "Mode simulation — achats fictifs.");
            actualiser.setDisable(false);
            lignes.setDisable(false);
        }, erreur -> {
            statut.setText((message.isEmpty() ? "" : message + " ") + "Actualisation impossible : " + erreur.getMessage());
            actualiser.setDisable(false);
            lignes.setDisable(false);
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
        // Pas de pastille de prix vide pour un set déjà possédé.
        if (!ensemble.possede()) prix.getStyleClass().add("coins");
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
        User utilisateur = AppConfig.utilisateur();
        if (utilisateur == null) return;
        lignes.setDisable(true);
        actualiser.setDisable(true);
        statut.setText("Opération en cours…");
        Background.executer(() -> {
            if (ensemble.possede()) AppConfig.BOUTIQUE.equiper(identite, ensemble.id());
            else AppConfig.BOUTIQUE.acheter(identite, ensemble.id());
            return null;
        }, resultat -> {
            if (AppConfig.utilisateur() != utilisateur) return;
            charger(ensemble.possede() ? "Set équipé." : "Achat effectué. Tu peux maintenant équiper ce set.");
        }, erreur -> {
            if (AppConfig.utilisateur() != utilisateur) return;
            charger("Opération non confirmée : " + erreur.getMessage());
        });
    }
}
