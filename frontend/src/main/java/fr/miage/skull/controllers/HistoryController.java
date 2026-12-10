package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.GameHistory;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.FlowPane;
import javafx.scene.control.Separator;

/** Construit les cartes de l’historique et permet de signaler les autres participants. */
public class HistoryController {
    @FXML
    private VBox lignes;

    @FXML
    private void initialize() {
        for (var partie : AppConfig.HISTORIQUE.recentes(AppConfig.utilisateur())) {

            var carte = new VBox(14);
            carte.getStyleClass().addAll("data-row", "history-card");

            // En-tête : identifiant et résultat
            var id = new Label(partie.id());
            id.getStyleClass().add("history-id");

            var resultat = new Label(partie.gagne() ? "VICTOIRE" : "DÉFAITE");
            resultat.getStyleClass().add(
                    partie.gagne() ? "history-win" : "history-loss"
            );

            var entete = new HBox(
                    15,
                    information("PARTIE", id),
                    espaceur(),
                    resultat
            );

            entete.setAlignment(Pos.CENTER_LEFT);

            // Informations principales
            var gagnant = new Label(partie.gagnant());
            gagnant.getStyleClass().add("history-value");

            var defis = new Label(String.valueOf(partie.defis()));
            defis.getStyleClass().add("history-value");

            var statistiques = new HBox(
                    20,
                    information("VAINQUEUR", gagnant),
                    information("DÉFIS RÉUSSIS", defis)
            );

            // Participants
            var titreJoueurs = new Label("PARTICIPANTS");
            titreJoueurs.getStyleClass().add("history-caption");

            var joueurs = new FlowPane();
            joueurs.setHgap(16);
            joueurs.setVgap(10);
            joueurs.setAlignment(Pos.CENTER);

            for (String joueur : partie.joueurs()) {

                var nom = new Label(joueur);
                nom.getStyleClass().add("history-player-name");

                var element = new VBox(5);
                element.setAlignment(Pos.CENTER);
                element.getStyleClass().add("history-player");
                element.getChildren().add(nom);

                if (!joueur.equals(AppConfig.utilisateur().pseudo())) {

                    var signaler = new Button("⚑ Signaler");
                    signaler.getStyleClass().add("history-report");

                    // Le bouton reste dans la mise en page pour éviter un déplacement au survol.
                    signaler.setVisible(false);

                    element.hoverProperty().addListener(
                            (observable, ancien, v) -> signaler.setVisible(v)
                    );

                    signaler.setOnAction(evenement -> signaler(partie, joueur));

                    element.getChildren().add(signaler);

                } else {

                    var vous = new Label("Vous");
                    vous.getStyleClass().add("history-caption");
                    element.getChildren().add(vous);
                }

                joueurs.getChildren().add(element);
            }

            // Récompenses
            var points = new Label("+" + partie.points());
            points.getStyleClass().addAll("points", "history-reward");

            var pieces = new Label("+" + partie.pieces());
            pieces.getStyleClass().addAll("coins", "history-reward");

            // Bouton de détail
            var detail = new Button("Détail  ›");
            detail.getStyleClass().add("history-detail");

            detail.setOnAction(evenement -> {
                // Transmet la partie sélectionnée avant le chargement de la vue.
                HistoryDetailsController.selectionner(partie);
                NavigationManager.aller("history-details");
            });

            var pied = new HBox(
                    20,
                    information("POINTS", points),
                    information("PIÈCES", pieces),
                    detail
            );

            pied.setAlignment(Pos.CENTER_LEFT);

            // Assemblage de la carte
            carte.getChildren().addAll(
                    entete,
                    new Separator(),
                    statistiques,
                    titreJoueurs,
                    joueurs,
                    new Separator(),
                    pied
            );

            lignes.getChildren().add(carte);
        }
    }

    private void signaler(GameHistory partie, String joueur) {
        var dialogue = new TextInputDialog();
        dialogue.setTitle("Signalement");
        dialogue.setHeaderText("Signaler " + joueur);
        dialogue.setContentText("Motif :");
        // Un motif vide ou une annulation ne crée aucun signalement.
        dialogue.showAndWait().filter(s -> !s.isBlank()).ifPresent(s -> {
            AppConfig.HISTORIQUE.signaler(AppConfig.utilisateur(), partie.id(), joueur, s.trim());
            new Alert(Alert.AlertType.INFORMATION, "Signalement enregistré dans le mock.").showAndWait();
        });
    }

    private Region espaceur() {
        var espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        return espace;
    }

    private VBox information(String titre, Label valeur) {
        var legende = new Label(titre);
        legende.getStyleClass().add("history-caption");

        var bloc = new VBox(4, legende, valeur);

        bloc.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bloc, Priority.ALWAYS);

        return bloc;
    }
}
