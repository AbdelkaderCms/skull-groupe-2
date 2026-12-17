package fr.miage.skull.controllers;

import fr.miage.skull.models.GameHistory;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Présente le résultat d’une partie et le déroulement de ses manches.
 */
public class HistoryDetailsController {

    private static GameHistory selection;

    public static void selectionner(GameHistory partie) {
        selection = partie;
    }

    @FXML
    private VBox lignes;

    @FXML
    private void initialize() {

        if (selection == null) return;

        // Récapitulatif de la partie
        var resume = new VBox(14);
        resume.getStyleClass().addAll(
                "data-row", "history-card"
        );

        var id = new Label(selection.id());
        id.getStyleClass().add("history-id");

        var resultat = new Label(HistoryController.libelleResultat(selection));
        resultat.getStyleClass().add(selection.resultatConnu()
                ? (selection.gagne() ? "history-win" : "history-loss") : "history-value");

        var entete = new HBox(
                15,
                information("IDENTIFIANT DE LA PARTIE", id),
                espaceur(),
                resultat
        );

        entete.setAlignment(Pos.CENTER_LEFT);

        var gagnant = new Label(selection.resultatConnu() ? selection.gagnant() : "—");
        gagnant.getStyleClass().add("history-value");

        var points = HistoryController.recompense(selection.points(), "points");
        var pieces = HistoryController.recompense(selection.pieces(), "coins");

        var statistiques = new HBox(
                20,
                information("VAINQUEUR", gagnant),
                information("POINTS", points),
                information("PIÈCES", pieces)
        );

        resume.getChildren().addAll(
                entete,
                new Separator(),
                statistiques
        );

        lignes.getChildren().add(resume);

        // Titre de la section des manches
        var titreSection = new Label(
                "Déroulement de la partie"
        );
        titreSection.getStyleClass().add(
                "round-section-title"
        );

        var nombre = new Label(selection.detailsDisponibles()
                ? selection.manches().size() + " manches" : "");
        nombre.getStyleClass().add("dark");

        var section = new HBox(
                15, titreSection, espaceur(), nombre
        );

        section.setAlignment(Pos.CENTER_LEFT);

        lignes.getChildren().add(section);

        // Le nombre et les résultats des manches ne sont pas encore transmis en mode API.
        if (!selection.detailsDisponibles()) {
            var message = new Label("Le détail des manches n'est pas encore disponible.");
            message.getStyleClass().add("dark");
            message.setWrapText(true);
            lignes.getChildren().add(message);
            return;
        }

        // Affichage des différentes manches
        int numeroManche = 1;

        for (var manche : selection.manches()) {

            var carte = new VBox(12);
            carte.getStyleClass().addAll(
                    "data-row", "history-card"
            );

            // Numéro et titre de la manche
            var numero = new Label(String.valueOf(numeroManche));
            numero.getStyleClass().add("round-number");

            var titre = new Label("Manche " + numeroManche);
            titre.getStyleClass().add("round-title");

            // Résultat de la manche
            var statut = new Label(
                    manche.reussi() ? "RÉUSSITE" : "ÉCHEC"
            );

            statut.getStyleClass().add(
                    manche.reussi()
                            ? "history-win"
                            : "history-loss"
            );

            var enteteManche = new HBox(
                    12, numero, titre, espaceur(), statut
            );

            enteteManche.setAlignment(Pos.CENTER_LEFT);

            // Informations de la manche
            var defieur = new Label(manche.defieur());
            defieur.getStyleClass().add("history-value");

            var enchere = new Label(String.valueOf(manche.enchere()));
            enchere.getStyleClass().add("history-value");

            var tuilePerdue = new Label(manche.tuilePerdue());
            tuilePerdue.getStyleClass().add("history-value");

            var details = new HBox(
                    20,
                    information("CHALLENGER", defieur),
                    information("ENCHÈRE", enchere),
                    information("TUILE PERDUE", tuilePerdue)
            );

            carte.getChildren().addAll(
                    enteteManche,
                    new Separator(),
                    details
            );

            lignes.getChildren().add(carte);

            numeroManche++;
        }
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

        bloc.setPrefWidth(0);
        bloc.setMaxWidth(Double.MAX_VALUE);

        valeur.setWrapText(true);

        HBox.setHgrow(bloc, Priority.ALWAYS);

        return bloc;
    }

    @FXML
    private void retour() {
        NavigationManager.aller("history");
    }
}
