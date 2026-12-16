package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.utils.NavigationManager;
import fr.miage.skull.utils.Background;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Affiche les participants connus et les places libres ; les arrivées sont simulées en mode mock.
 */
public class WaitingRoomController {
    private static CreatedGame selection;

    public static void selectionner(CreatedGame partie) {
        selection = partie;
    }

    @FXML
    private Label idPartie, nombre, statut;
    @FXML
    private ProgressBar progression;
    @FXML
    private TilePane emplacements;
    @FXML
    private Button simuler, demarrer, quitter, actualiser;
    private final List<String> participants = new ArrayList<>();
    private CreatedGame partie;
    private boolean lancementProgramme;

    @FXML
    private void initialize() {
        // Consomme la partie transmise par la vue précédente.
        partie = selection;
        selection = null;
        if (partie == null) {
            statut.setText("Aucune partie sélectionnée.");
            simuler.setDisable(true);
            actualiser.setDisable(true);
            quitter.setDisable(true);
            return;
        }
        participants.addAll(partie.pseudoJoueurs());
        // Place le joueur courant en premier, puis trie les autres pseudos.
        participants.sort(Comparator.comparing((String joueur) -> !joueur.equals(AppConfig.pseudo())).thenComparing(Comparator.naturalOrder()));
        idPartie.setText(String.valueOf(partie.id()));
        // En API, seul l’état initial est connu : aucun faux participant ni départ local.
        simuler.setVisible(!AppConfig.MODE_API);
        simuler.setManaged(!AppConfig.MODE_API);
        actualiser.setVisible(AppConfig.MODE_API);
        actualiser.setManaged(AppConfig.MODE_API);
        quitter.setDisable(false);
        afficher();
    }

    private void afficher() {
        emplacements.getChildren().clear();
        for (int i = 0; i < partie.nbJoueurs(); i++) {
            boolean occupe = i < participants.size();
            String nom = occupe ? participants.get(i) : "En attente…";
            var etiquette = new Label(nom);
            etiquette.setWrapText(true);
            etiquette.getStyleClass().add("history-player-name");
            var legende = new Label(!occupe ? "Place libre" : nom.equals(AppConfig.pseudo()) ? "Vous" : "Participant");
            legende.getStyleClass().add("history-caption");
            var slot = new VBox(8, etiquette, legende);
            slot.setAlignment(Pos.CENTER);
            slot.getStyleClass().add("lobby-slot");
            emplacements.getChildren().add(slot);
        }
        nombre.setText(participants.size() + " / " + partie.nbJoueurs());
        progression.setProgress((double) participants.size() / partie.nbJoueurs());
        boolean complet = participants.size() >= partie.nbJoueurs();
        simuler.setDisable(complet || AppConfig.MODE_API);
        // En mock, le remplissage complet déclenche le jeu sans bouton de lancement.
        demarrer.setVisible(false);
        demarrer.setManaged(false);
        statut.setText(AppConfig.MODE_API ? "État reçu du serveur. Le lancement API reste à intégrer." : complet ? "Salle complète : lancement automatique…" : "En attente des joueurs — simulation locale.");
        if (complet && !AppConfig.MODE_API && !lancementProgramme) {
            lancementProgramme = true;
            quitter.setDisable(true);
            // Une salle peut être complète dès initialize(), avant son rattachement à la scène.
            if (emplacements.getScene() == null) {
                emplacements.sceneProperty().addListener((observable, ancienneScene, nouvelleScene) -> {
                    if (nouvelleScene != null) programmerLancement();
                });
            } else {
                programmerLancement();
            }
        }
    }

    // Diffère la navigation pour laisser FXMLLoader terminer le chargement de la salle.
    private void programmerLancement() {
        javafx.application.Platform.runLater(() -> {
            if (emplacements.getScene() == null || !lancementProgramme) return;
            try {
                GameController.selectionner(new CreatedGame(partie.id(), Set.copyOf(participants), partie.nbJoueurs(), partie.nbIA()));
                NavigationManager.aller("game");
            } catch (RuntimeException erreur) {
                lancementProgramme = false;
                quitter.setDisable(false);
                statut.setText("Lancement impossible : " + erreur.getMessage());
                erreur.printStackTrace();
            }
        });
    }

    @FXML
    // Les humains simulés rejoignent la même salle via le service mock.
    private void simulerArrivee() {
        if (partie == null || AppConfig.MODE_API || participants.size() >= partie.nbJoueurs()) return;
        int nombre = 1;
        while (participants.contains("Joueur simulé " + nombre)) nombre++;
        try {
            CreatedGame actualisee = AppConfig.PARTIE.rejoindre(partie.id(), "Joueur simulé " + nombre);
            participants.clear();
            participants.addAll(actualisee.pseudoJoueurs());
            afficher();
        } catch (Exception erreur) {
            statut.setText(erreur.getMessage());
        }
    }

    @FXML
    private void copierId() {
        if (partie == null) return;
        var contenu = new ClipboardContent();
        contenu.putString(String.valueOf(partie.id()));
        Clipboard.getSystemClipboard().setContent(contenu);
    }

    @FXML
    private void actualiser() {
        if (!AppConfig.MODE_API || partie == null) return;
        actualiser.setDisable(true);
        quitter.setDisable(true);
        Background.executer(() -> AppConfig.PARTIE.consulter(partie.id()), resultat -> {
            partie = resultat;
            participants.clear();
            participants.addAll(resultat.pseudoJoueurs());
            participants.sort(Comparator.comparing((String joueur) -> !joueur.equals(AppConfig.pseudo())).thenComparing(Comparator.naturalOrder()));
            afficher();
            actualiser.setDisable(false);
            quitter.setDisable(false);
        }, erreur -> {
            statut.setText("Actualisation impossible : " + erreur.getMessage());
            actualiser.setDisable(false);
            quitter.setDisable(false);
        });
    }

    @FXML
    private void quitter() {
        if (partie == null) return;
        if (AppConfig.MODE_API) {
            quitter.setDisable(true);
            actualiser.setDisable(true);
            Background.executer(() -> {
                AppConfig.PARTIE.quitter(partie.id(), AppConfig.pseudo());
                return null;
            }, resultat -> NavigationManager.aller("menu"), erreur -> {
                statut.setText("Départ impossible : " + erreur.getMessage());
                quitter.setDisable(false);
                actualiser.setDisable(false);
            });
            return;
        }
        try {
            AppConfig.PARTIE.quitter(partie.id(), AppConfig.pseudo());
            NavigationManager.aller("menu");
        } catch (Exception erreur) {
            statut.setText("Départ impossible : " + erreur.getMessage());
        }
    }
}
