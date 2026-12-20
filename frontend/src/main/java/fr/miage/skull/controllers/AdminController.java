package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.Report;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Affiche les signalements et transmet les décisions de l'administrateur au service. */
public class AdminController {
    @FXML
    private VBox lignes;
    @FXML
    private Label statut;
    @FXML
    private Button boutonActualiser, boutonDeconnexion;

    private boolean operationEnCours;

    private boolean estAutorise() {
        return AppConfig.utilisateur() != null && AppConfig.utilisateur().administrateur();
    }

    @FXML
    private void initialize() {
        actualiser();
    }

    @FXML
    private void actualiser() {
        if (operationEnCours) return;
        if (!estAutorise()) {
            lignes.getChildren().clear();
            statut.setText("Accès réservé à l'administration.");
            return;
        }
        charger("");
    }

    private void charger(String confirmation) {
        lignes.getChildren().clear();
        occupe(true);
        statut.setText(confirmation + "Chargement des signalements…");
        Background.executer(AppConfig.SIGNALEMENTS::enAttente, signalements -> {
            occupe(false);
            afficherSignalements(signalements, confirmation);
        }, erreur -> {
            occupe(false);
            statut.setText(confirmation + "Signalements inaccessibles : " + erreur.getMessage());
        });
    }

    private void afficherSignalements(List<Report> signalements, String confirmation) {
        String message = signalements.isEmpty() ? "Aucun signalement à traiter." : "Signalements à traiter : " + signalements.size();
        if (signalements.stream().anyMatch(signalement -> !AppConfig.SIGNALEMENTS.peutBannir(signalement))) {
            message += "\nBannissement indisponible : identifiant du membre absent.";
        }
        if (signalements.stream().anyMatch(signalement -> !AppConfig.SIGNALEMENTS.peutRejeter(signalement))) {
            message += "\nRejet indisponible : identifiant du signalement absent.";
        }
        statut.setText(confirmation + message);
        for (var signalement : signalements) ajouterCarte(signalement);
    }

    private void ajouterCarte(Report signalement) {
        var nom = new Label(signalement.designation());
        nom.getStyleClass().add("history-id");
        var legende = new Label("JOUEUR SIGNALÉ");
        legende.getStyleClass().add("history-caption");
        var titreMotif = new Label("MOTIF DU SIGNALEMENT");
        titreMotif.getStyleClass().add("history-caption");
        var motif = new Label(signalement.motif());
        motif.setWrapText(true);
        var rejeter = new Button("Rejeter la demande");
        rejeter.getStyleClass().add("admin-reject");
        rejeter.setDisable(!AppConfig.SIGNALEMENTS.peutRejeter(signalement));
        var bannir = new Button("Bannir le joueur");
        bannir.getStyleClass().add("admin-ban");
        bannir.setDisable(!AppConfig.SIGNALEMENTS.peutBannir(signalement));
        rejeter.setOnAction(evenement -> traiter(signalement, false));
        bannir.setOnAction(evenement -> traiter(signalement, true));
        var actions = new HBox(12, rejeter, bannir);
        actions.setAlignment(Pos.CENTER_RIGHT);
        var carte = new VBox(10, legende, nom, new Separator(), titreMotif, motif, actions);
        carte.getStyleClass().addAll("data-row", "history-card");
        lignes.getChildren().add(carte);
    }

    private void traiter(Report signalement, boolean bannir) {
        if (!estAutorise() || operationEnCours) return;
        var service = AppConfig.SIGNALEMENTS;
        if (bannir ? !service.peutBannir(signalement) : !service.peutRejeter(signalement)) return;
        // Demande une confirmation avant d'envoyer une décision.
        var dialogue = new Alert(Alert.AlertType.CONFIRMATION,
                bannir ? "Bannir " + signalement.designation() + " ?" : "Rejeter ce signalement ?",
                ButtonType.OK, ButtonType.CANCEL);
        if (dialogue.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        occupe(true);
        statut.setText("Traitement du signalement…");
        Background.executer(() -> {
            if (bannir) service.bannir(signalement);
            else service.rejeter(signalement);
            return null;
        }, resultat -> {
            charger(bannir ? "Joueur banni. " : "Signalement rejeté. ");
        }, erreur -> {
            occupe(false);
            lignes.getChildren().clear();
            statut.setText("Action non confirmée : " + erreur.getMessage() + ". Actualisez la liste avant de réessayer.");
        });
    }

    private void occupe(boolean valeur) {
        operationEnCours = valeur;
        lignes.setDisable(valeur);
        boutonActualiser.setDisable(valeur);
        boutonDeconnexion.setDisable(valeur);
    }

    @FXML
    private void deconnecter() {
        if (operationEnCours) return;
        AppConfig.session(null);
        NavigationManager.aller("login");
    }
}
