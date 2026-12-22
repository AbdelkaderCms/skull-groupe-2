package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.User;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** Construit les cartes de l'historique et permet de signaler les participants humains. */
public class HistoryController {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private VBox lignes;
    private User utilisateur;
    private boolean signalementEnCours;

    @FXML
    private void initialize() {
        utilisateur = AppConfig.utilisateur();
        if (utilisateur == null) {
            afficherMessage("Aucun utilisateur connecté.");
            return;
        }
        afficherMessage("Chargement de l'historique…");
        Background.executer(() -> AppConfig.HISTORIQUE.recentes(utilisateur),
                historique -> {
                    if (vueActive()) afficherHistorique(historique);
                },
                erreur -> {
                    if (vueActive()) afficherMessage("Historique inaccessible : " + erreur.getMessage());
                });
    }

    private boolean vueActive() {
        return lignes.getScene() != null && utilisateur != null
                && utilisateur.equals(AppConfig.utilisateur());
    }

    private void afficherMessage(String message) {
        var etiquette = new Label(message);
        etiquette.getStyleClass().add("dark");
        etiquette.setWrapText(true);
        lignes.getChildren().setAll(etiquette);
    }

    private void afficherHistorique(List<GameHistory> historique) {
        lignes.getChildren().clear();
        if (historique.isEmpty()) {
            afficherMessage("Aucune partie dans votre historique.");
            return;
        }
        for (var partie : historique) lignes.getChildren().add(carte(partie));
    }

    private VBox carte(GameHistory partie) {
        var carte = new VBox(14);
        carte.getStyleClass().addAll("data-row", "history-card");

        // En-tête : identifiant, date et résultat de la partie.
        var id = new Label(partie.id());
        id.getStyleClass().add("history-id");

        var resultat = new Label(libelleResultat(partie));
        if (partie.resultatConnu()) {
            resultat.getStyleClass().add(partie.gagne() ? "history-win" : "history-loss");
        } else {
            resultat.getStyleClass().add("history-value");
        }

        var entete = new HBox(15, information("PARTIE", id), espaceur(), resultat);
        entete.setAlignment(Pos.CENTER_LEFT);

        var gagnant = new Label(partie.resultatConnu() ? partie.gagnant() : "—");
        gagnant.getStyleClass().add("history-value");
        var defis = new Label(String.valueOf(partie.defis()));
        defis.getStyleClass().add("history-value");
        var statistiques = new HBox(20, information("VAINQUEUR", gagnant),
                information("DÉFIS RÉUSSIS", defis));

        if (partie.date() != null) {
            var date = new Label(partie.date().format(FORMAT_DATE));
            date.getStyleClass().add("history-value");
            statistiques.getChildren().add(information("DATE", date));
        }

        var titreJoueurs = new Label("PARTICIPANTS");
        titreJoueurs.getStyleClass().add("history-caption");
        var joueurs = new FlowPane();
        joueurs.setHgap(16);
        joueurs.setVgap(10);
        joueurs.setAlignment(Pos.CENTER);
        for (var joueur : partie.joueurs()) {
            joueurs.getChildren().add(participant(joueur));
        }

        // Les valeurs absentes sont affichées comme telles, jamais remplacées par un faux gain.
        var points = recompense(partie.points(), "points");
        var pieces = recompense(partie.pieces(), "coins");
        var detail = new Button("Détail  ›");
        detail.getStyleClass().add("history-detail");
        detail.setOnAction(evenement -> {
            HistoryDetailsController.selectionner(partie);
            NavigationManager.aller("history-details");
        });

        var pied = new HBox(20, information("POINTS", points),
                information("PIÈCES", pieces), detail);
        pied.setAlignment(Pos.CENTER_LEFT);

        carte.getChildren().addAll(entete, new Separator(), statistiques,
                titreJoueurs, joueurs, new Separator(), pied);
        return carte;
    }

    private VBox participant(GameHistory.Participant joueur) {
        var nom = new Label(joueur.pseudo());
        nom.getStyleClass().add("history-player-name");

        var element = new VBox(5);
        element.setAlignment(Pos.CENTER);
        element.getStyleClass().add("history-player");
        element.getChildren().add(nom);

        // En API, un signalement exige encore l'identifiant du membre.
        if (joueur.peutEtreSignalePar(utilisateur) && (!AppConfig.MODE_API || joueur.id() != null)) {
            var signaler = new Button("⚑ Signaler");
            signaler.getStyleClass().add("history-report");
            // Conserve l'espace du bouton pour éviter un déplacement de la carte au survol.
            signaler.setVisible(false);
            element.hoverProperty().addListener((observable, ancien, survole) -> signaler.setVisible(survole));
            signaler.setOnAction(evenement -> signaler(joueur, signaler));
            element.getChildren().add(signaler);
        } else {
            var legende = new Label(joueur.membre() ? "Vous" : "IA");
            legende.getStyleClass().add("history-caption");
            element.getChildren().add(legende);
        }
        return element;
    }

    private void signaler(GameHistory.Participant joueur, Button bouton) {
        if (signalementEnCours || !vueActive()) return;
        var dialogue = new TextInputDialog();
        dialogue.setTitle("Signalement");
        dialogue.setHeaderText("Signaler " + joueur.pseudo());
        dialogue.setContentText("Motif :");

        dialogue.showAndWait().filter(motif -> !motif.isBlank()).ifPresent(motif -> {
            if (!vueActive()) return;
            signalementEnCours = true;
            bouton.setDisable(true);
            Background.executer(() -> {
                AppConfig.HISTORIQUE.signaler(utilisateur, joueur, motif.trim());
                return null;
            }, resultat -> {
                signalementEnCours = false;
                bouton.setDisable(false);
                if (vueActive()) {
                    new Alert(Alert.AlertType.INFORMATION, "Signalement enregistré.").showAndWait();
                }
            }, erreur -> {
                signalementEnCours = false;
                bouton.setDisable(false);
                if (vueActive()) {
                    new Alert(Alert.AlertType.ERROR, "Signalement impossible : " + erreur.getMessage()).showAndWait();
                }
            });
        });
    }

    static String libelleResultat(GameHistory partie) {
        if (!partie.resultatConnu()) return "RÉSULTAT INDISPONIBLE";
        return partie.gagne() ? "VICTOIRE" : "DÉFAITE";
    }

    static Label recompense(Integer montant, String style) {
        var etiquette = new Label(montant == null ? "—" : "+" + montant);
        etiquette.getStyleClass().add("history-reward");
        if (montant != null) etiquette.getStyleClass().add(style);
        else etiquette.setTooltip(new Tooltip("Information non disponible"));
        return etiquette;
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
