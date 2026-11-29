package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.Report;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Affiche les demandes de signalement et permet à l’administrateur de les traiter. */
public class AdminController {
    @FXML
    private VBox rows;
    @FXML
    private Label status;
    private boolean authorized() {
        return AppConfig.user() != null && AppConfig.user().admin();
    }
    @FXML
    private void initialize() {
        refresh();
    }
    @FXML
    private void refresh() {
        rows.getChildren().clear();
        // Ce contrôle local ne remplace pas une autorisation côté serveur.
        if (!authorized()) {
            status.setText("Accès réservé à l'administration.");
            return;
        }
        var reports = AppConfig.REPORTS.pending();
        status.setText(reports.isEmpty() ? "Aucun signalement à traiter." : "Signalements à traiter : " + reports.size());
        for (var report : reports) {
            var name = new Label(report.player());
            name.getStyleClass().add("history-id");
            var caption = new Label("JOUEUR SIGNALÉ");
            caption.getStyleClass().add("history-caption");
            var reasonTitle = new Label("MOTIF DU SIGNALEMENT");
            reasonTitle.getStyleClass().add("history-caption");
            var reason = new Label(report.reason());
            reason.setWrapText(true);
            var reject = new Button("Rejeter la demande");
            reject.getStyleClass().add("admin-reject");
            var ban = new Button("Bannir le joueur");
            ban.getStyleClass().add("admin-ban");
            reject.setOnAction(e -> decide(report, false));
            ban.setOnAction(e -> decide(report, true));
            var actions = new HBox(12, reject, ban);
            actions.setAlignment(Pos.CENTER_RIGHT);
            var card = new VBox(10, caption, name, new Separator(), reasonTitle, reason, actions);
            card.getStyleClass().addAll("data-row", "history-card");
            rows.getChildren().add(card);
        }
    }
    private void decide(Report report, boolean ban) {
        if (!authorized()) return;
        // Demande une confirmation avant de modifier les signalements.
        var dialog = new Alert(Alert.AlertType.CONFIRMATION, ban ? "Bannir " + report.player() + " ?" : "Rejeter ce signalement ?", ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        if (ban) AppConfig.REPORTS.ban(report.id());
        else AppConfig.REPORTS.reject(report.id());
        refresh();
    }
    @FXML
    private void logout() {
        AppConfig.session(null);
        NavigationManager.go("login");
    }
}
