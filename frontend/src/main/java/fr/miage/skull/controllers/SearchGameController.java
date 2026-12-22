package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.AvailableGame;
import fr.miage.skull.services.api.ApiPartieSocket;
import javafx.application.Platform;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Locale;

/**
 * Recherche locale dans les parties reçues du service et accès à la salle d’attente.
 */
public class SearchGameController {
    @FXML
    private TextField idPartie, nomJoueur;
    @FXML
    private ComboBox<String> joueurs, ia;
    @FXML
    private GridPane resultats;
    @FXML
    private Label statut;
    @FXML
    private Button actualiser;
    private List<AvailableGame> parties = List.of();
    private boolean occupe;

    @FXML
    private void initialize() {
        joueurs.getItems().addAll("Tous", "3", "4", "5", "6");
        ia.getItems().addAll("Tous", "0", "1", "2", "3", "4", "5");
        joueurs.setValue("Tous");
        ia.setValue("Tous");
        idPartie.textProperty().addListener((observable, ancien, valeur) -> afficher());
        nomJoueur.textProperty().addListener((observable, ancien, valeur) -> afficher());
        joueurs.valueProperty().addListener((observable, ancien, valeur) -> afficher());
        ia.valueProperty().addListener((observable, ancien, valeur) -> afficher());
        recharger();
    }

    @FXML
    private void reinitialiser() {
        idPartie.clear();
        nomJoueur.clear();
        joueurs.setValue("Tous");
        ia.setValue("Tous");
    }

    // Charge la liste hors du thread JavaFX ; les filtres restent locaux.
    @FXML
    private void recharger() {
        if (occupe) return;
        occupe = true;
        actualiser.setDisable(true);
        statut.setText("Chargement…");
        Background.executer(() -> AppConfig.PARTIE.disponibles(), lister -> {
            parties = lister;
            terminer();
            afficher();
        }, erreur -> {
            terminer();
            statut.setText("Recherche impossible : " + erreur.getMessage());
        });
    }

    private void terminer() {
        occupe = false;
        actualiser.setDisable(false);
    }

    private void afficher() {
        if (occupe) return;
        resultats.getChildren().clear();
        String id = idPartie.getText().trim();
        String nom = nomJoueur.getText().trim().toLowerCase(Locale.ROOT);
        int indice = 0;
        // Tous les filtres sont cumulables ; le nombre de joueurs désigne la capacité totale.
        for (AvailableGame partie : parties) {
            if (!Long.toString(partie.id()).contains(id)
                    || (!nom.isEmpty() && partie.pseudosJoueurs().stream()
                            .noneMatch(pseudo -> pseudo.toLowerCase(Locale.ROOT).contains(nom)))
                    || !correspond(joueurs.getValue(), partie.capacite())
                    || !correspond(ia.getValue(), partie.ia())) continue;
            resultats.add(carte(partie), indice % 2, indice / 2);
            indice++;
        }
        statut.setText(indice == 0 ? "Aucune partie disponible pour ces filtres." : indice + " partie(s) disponible(s)");
    }

    private boolean correspond(String filtre, int valeur) {
        return filtre == null || filtre.equals("Tous") || filtre.equals(Integer.toString(valeur));
    }

    private VBox carte(AvailableGame partie) {
        Label titre = new Label("Partie " + partie.id());
        titre.getStyleClass().add("history-id");
        Label participants = new Label("Joueurs : " + String.join(", ", partie.pseudosJoueurs().stream().sorted().toList()));
        participants.setWrapText(true);
        Button rejoindre = new Button("Rejoindre");
        rejoindre.getStyleClass().add("history-detail");
        rejoindre.setOnAction(evenement -> rejoindre(partie));
        HBox details = new HBox(14, information("JOUEURS", partie.rejoints() + " / " + partie.capacite()),
                information("IA", Integer.toString(partie.ia())), rejoindre);
        details.setAlignment(Pos.CENTER_LEFT);
        VBox carte = new VBox(12, titre, participants, new Separator(), details);
        carte.getStyleClass().addAll("data-row", "history-card");
        carte.setMaxWidth(Double.MAX_VALUE);
        return carte;
    }

    private VBox information(String legende, String valeur) {
        Label etiquette = new Label(legende);
        etiquette.getStyleClass().add("history-caption");
        Label numero = new Label(valeur);
        numero.getStyleClass().add("history-value");
        VBox bloc = new VBox(4, etiquette, numero);
        HBox.setHgrow(bloc, Priority.ALWAYS);
        return bloc;
    }

    // Le service vérifie à nouveau la disponibilité avant la navigation.
    private void rejoindre(AvailableGame partie) {
        if (occupe || AppConfig.pseudo().isBlank()) return;
        String pseudo = AppConfig.pseudo();
        occupe = true;
        actualiser.setDisable(true);
        resultats.setDisable(true);
        statut.setText("Connexion à la partie…");
        if (AppConfig.MODE_API) {
            // Le dernier joueur doit déjà écouter les notifications avant d'envoyer sa demande.
            ApiPartieSocket connexion = new ApiPartieSocket(AppConfig.HTTP_JEUX, partie.id());
            connexion.connecter().whenComplete((resultat, erreur) -> Platform.runLater(() -> {
                if (statut.getScene() == null || !pseudo.equals(AppConfig.pseudo())) {
                    connexion.close();
                    return;
                }
                // Ne pas rejoindre sans abonnement : le dernier entrant pourrait déclencher
                // immédiatement le début de la manche et les premiers coups des IA.
                if (erreur != null || connexion.estFermee()) {
                    connexion.close();
                    terminer();
                    resultats.setDisable(false);
                    statut.setText("Connexion à la partie impossible : WebSocket indisponible.");
                    return;
                }
                rejoindreServeur(partie, pseudo, connexion);
            }));
        } else rejoindreServeur(partie, pseudo, null);
    }

    private void rejoindreServeur(AvailableGame partie, String pseudo, ApiPartieSocket connexion) {
        Background.executer(() -> AppConfig.PARTIE.rejoindre(partie.id(), pseudo), rejoints -> {
            if (statut.getScene() == null || !pseudo.equals(AppConfig.pseudo())) {
                if (connexion != null) connexion.close();
                try {
                    if (!AppConfig.MODE_API) AppConfig.PARTIE.quitter(rejoints.id(), pseudo);
                } catch (Exception ignore) { /* Mock uniquement. */ }
                return;
            }
            WaitingRoomController.selectionner(rejoints, connexion);
            try {
                NavigationManager.aller("waiting-room");
            } catch (RuntimeException erreur) {
                if (connexion != null) connexion.close();
                terminer();
                resultats.setDisable(false);
                statut.setText("Salle inaccessible : " + erreur.getMessage());
            }
        }, erreur -> {
            if (connexion != null) connexion.close();
            terminer();
            resultats.setDisable(false);
            statut.setText("Connexion impossible : " + erreur.getMessage());
        });
    }
}
