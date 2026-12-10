package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.User;

import java.util.Optional;
import fr.miage.skull.services.AccountBannedException;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Contrôle les identifiants et affiche les erreurs de connexion. */
public class LoginController {
    @FXML
    private TextField courriel;
    @FXML
    private PasswordField motDePasse;
    @FXML
    private Label retourUtilisateur;

    @FXML
    private void soumettre() {
        String adresse = courriel.getText().trim();
        String motDePasseSaisi = motDePasse.getText();
        if (!adresse.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || motDePasseSaisi.isBlank()) {
            retourUtilisateur.setText("Adresse mail ou mot de passe invalide.");
            return;
        }
        Optional<User> resultat;
        // Le bannissement est distingué d’un simple échec d’authentification.
        try {
            resultat = AppConfig.AUTHENTIFICATION.connecter(adresse, motDePasseSaisi);
        } catch (AccountBannedException evenement) {
            retourUtilisateur.setText("Votre compte a été banni par un administrateur. Vous ne pouvez plus vous connecter.");
            return;
        }
        if (resultat.isEmpty()) {
            retourUtilisateur.setText("Adresse mail ou mot de passe incorrect.");
            return;
        }
        // Enregistre la session avant de charger une vue qui utilise le profil.
        AppConfig.session(resultat.get());
        NavigationManager.aller(resultat.get().administrateur() ? "admin" : "menu");
    }

    @FXML
    private void changerVue() {
        NavigationManager.aller("register");
    }
}
