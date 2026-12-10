package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Affiche le classement fourni par le service et met en évidence le joueur connecté. */
public class RankingController {
    @FXML
    private VBox lignes;

    @FXML
    private void initialize() {
        ajouterLigne("Rang", "Joueur", "Points", "Victoires", "data-header");
        int rang = 1;
        for (var entree : AppConfig.JOUEURS.classement(AppConfig.utilisateur()))
            ajouterLigne("#" + rang++, entree.nom(), "" + entree.points(), "" + entree.victoires(), entree.utilisateurCourant() ? "data-selected" : "data-row");
    }

    private void ajouterLigne(String texteRang, String nomJoueur, String textePoints, String texteVictoires, String style) {
        var ligne = new HBox(16);
        ligne.getStyleClass().add(style);

        String[] valeurs = {texteRang, nomJoueur, textePoints, texteVictoires};

        for (int i = 0; i < valeurs.length; i++) {
            var etiquette = new Label(valeurs[i]);

            // La couleur des points ne s’applique pas au titre de colonne.
            if (i == 2 && !style.equals("data-header")) {
                etiquette.getStyleClass().add("points");
            }

            etiquette.setMaxWidth(Double.MAX_VALUE);
            etiquette.setPrefWidth(200);
            HBox.setHgrow(etiquette, Priority.ALWAYS);
            ligne.getChildren().add(etiquette);
        }

        lignes.getChildren().add(ligne);
    }
}
