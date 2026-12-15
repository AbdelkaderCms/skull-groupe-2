package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.NavigationManager;
import fr.miage.skull.utils.Background;
import fr.miage.skull.models.MarketSet;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Affiche le set équipé et les accès aux fonctionnalités du jeu.
 */
public class MenuController {
    @FXML
    private Label retourUtilisateur;
    @FXML
    private HBox tuilesEquipees;

    @FXML
    private void initialize() {
        if (AppConfig.MODE_API) {
            retourUtilisateur.setText("Chargement du set équipé…");
            var utilisateur = AppConfig.utilisateur();
            Background.executer(() -> AppConfig.BOUTIQUE.lister(utilisateur.pseudo()), ensembles -> {
                if (AppConfig.utilisateur() != utilisateur) return;
                var courant = ensembles.stream().filter(MarketSet::courant).findFirst();
                if (courant.isPresent()) {
                    tuilesEquipees.getChildren().setAll(TilePreview.creer(courant.get().id()));
                    retourUtilisateur.setText("");
                } else {
                    retourUtilisateur.setText("Aucun set équipé.");
                }
            }, erreur -> retourUtilisateur.setText("Set équipé inaccessible : " + erreur.getMessage()));
            return;
        }
        tuilesEquipees.getChildren().setAll(TilePreview.creer(
                AppConfig.BOUTIQUE.equipe(AppConfig.identiteBoutique())));
    }

    @FXML
    private void creerPartie() {
        NavigationManager.aller("create-game");
    }

    @FXML
    private void rechercherPartie() {
        NavigationManager.aller("search-game");
    }

    @FXML
    private void enAttente() {
        retourUtilisateur.setText("Cet écran sera ajouté à la prochaine étape.");
    }
}
