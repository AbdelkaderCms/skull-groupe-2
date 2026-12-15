package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.RankingEntry;
import fr.miage.skull.utils.Background;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Affiche le classement fourni par le service et met en évidence le joueur connecté.
 */
public class RankingController {
    @FXML
    private VBox lignes;

    @FXML
    private void initialize() {
        var utilisateur = AppConfig.utilisateur();
        afficherMessage("Chargement du classement…");
        Background.executer(() -> AppConfig.JOUEURS.classement(utilisateur),
                this::afficherClassement,
                erreur -> afficherMessage("Impossible de charger le classement : " + erreur.getMessage()));
    }

    private void afficherClassement(List<RankingEntry> classement) {
        lignes.getChildren().clear();
        ajouterLigne("Rang", "Joueur", "Points", "Victoires", "data-header");
        if (classement.isEmpty()) {
            lignes.getChildren().add(new Label("Aucun joueur dans le classement."));
            return;
        }
        int rang = 1;
        for (var entree : classement) {
            ajouterLigne("#" + rang++, entree.nom(), "" + entree.points(), "" + entree.victoires(),
                    entree.utilisateurCourant() ? "data-selected" : "data-row");
        }
    }

    private void afficherMessage(String message) {
        lignes.getChildren().setAll(new Label(message));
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
