package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.MarketSet;
import fr.miage.skull.models.User;
import fr.miage.skull.services.api.ApiProfileService;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.util.Objects;

/**
 * Affiche le profil actualisé, le set équipé et les accès aux fonctionnalités du jeu.
 */
public class MenuController {
    @FXML
    private Label retourUtilisateur;
    @FXML
    private HBox tuilesEquipees;
    @FXML
    private NavController navigationController;

    @FXML
    private void initialize() {
        User utilisateur = AppConfig.utilisateur();
        if (utilisateur == null) return;

        if (AppConfig.MODE_API) {
            actualiserProfil(utilisateur);
        } else {
            tuilesEquipees.getChildren().setAll(TilePreview.creer(
                    AppConfig.BOUTIQUE.equipe(AppConfig.identiteBoutique())));
        }
    }

    // Le serveur fournit le nouveau solde et les points à chaque retour au menu.
    private void actualiserProfil(User utilisateur) {
        retourUtilisateur.setText("Actualisation du profil…");
        Background.executer(() -> new ApiProfileService(AppConfig.HTTP).consulter(utilisateur.administrateur()),
                profil -> {
                    if (!vueActive(utilisateur)) return;
                    if (!Objects.equals(utilisateur.id(), profil.id()) || !utilisateur.pseudo().equals(profil.pseudo())) {
                        chargerSet(utilisateur, "Profil serveur incohérent.");
                        return;
                    }
                    AppConfig.session(profil);
                    navigationController.actualiserProfil();
                    chargerSet(profil, "");
                }, erreur -> {
                    if (!vueActive(utilisateur)) return;
                    // Une erreur de profil n'empêche pas de récupérer le set équipé.
                    chargerSet(utilisateur, "Profil inaccessible : " + erreur.getMessage());
                });
    }

    private boolean vueActive(User utilisateur) {
        return retourUtilisateur.getScene() != null && AppConfig.utilisateur() == utilisateur;
    }

    private void chargerSet(User utilisateur, String erreurProfil) {
        afficherStatut(erreurProfil, "Chargement du set équipé…");
        Background.executer(() -> AppConfig.BOUTIQUE.lister(utilisateur.pseudo()), ensembles -> {
            if (!vueActive(utilisateur)) return;
            var courant = ensembles.stream().filter(MarketSet::courant).findFirst();
            if (courant.isPresent()) {
                tuilesEquipees.getChildren().setAll(TilePreview.creer(courant.get().id()));
                afficherStatut(erreurProfil, "");
            } else {
                afficherStatut(erreurProfil, "Aucun set équipé.");
            }
        }, erreur -> {
            if (vueActive(utilisateur)) {
                afficherStatut(erreurProfil, "Set équipé inaccessible : " + erreur.getMessage());
            }
        });
    }

    private void afficherStatut(String erreurProfil, String statutSet) {
        retourUtilisateur.setText(erreurProfil.isEmpty() ? statutSet
                : statutSet.isEmpty() ? erreurProfil : erreurProfil + "\n" + statutSet);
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
