package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.User;

import fr.miage.skull.utils.Background;
import javafx.scene.control.Button;
import fr.miage.skull.services.AccountBannedException;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Contrôle les identifiants et affiche les erreurs de connexion. */
public class LoginController {
    @FXML private Label identifiant;
    @FXML private Button boutonSoumettre, boutonChanger;
    @FXML
    private TextField courriel;
    @FXML
    private PasswordField motDePasse;
    @FXML
    private Label retourUtilisateur;

    @FXML
    private void initialize() {
        identifiant.setText(AppConfig.MODE_API ? "Pseudo" : "Adresse Mail");
    }

    @FXML
    private void soumettre() {
        String adresse = courriel.getText().trim();
        String motDePasseSaisi = motDePasse.getText();
        if ((adresse.isBlank() || (!AppConfig.MODE_API && !adresse.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))) || motDePasseSaisi.isBlank()) {
            retourUtilisateur.setText("Identifiant ou mot de passe invalide.");
            return;
        }
        occupe(true);
        retourUtilisateur.setText("Connexion en cours…");
        Background.executer(() -> AppConfig.AUTHENTIFICATION.connecter(adresse, motDePasseSaisi), resultat -> {
            occupe(false);
            if (resultat.isEmpty()) {
                retourUtilisateur.setText("Identifiant ou mot de passe incorrect.");
                return;
            }
            AppConfig.session(resultat.get());
            NavigationManager.aller(resultat.get().administrateur() ? "admin" : "menu");
        }, erreur -> {
            occupe(false);
            retourUtilisateur.setText(erreur instanceof AccountBannedException
                    ? "Votre compte a été banni." : erreur.getMessage());
        });
    }

    private void occupe(boolean valeur) {
        boutonSoumettre.setDisable(valeur);
        boutonChanger.setDisable(valeur);
    }

    @FXML
    private void changerVue() {
        NavigationManager.aller("register");
    }
}
