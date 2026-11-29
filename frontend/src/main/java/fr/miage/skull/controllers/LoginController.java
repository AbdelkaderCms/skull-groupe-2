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
    private TextField email;
    @FXML
    private PasswordField password;
    @FXML
    private Label feedback;

    @FXML
    private void submit() {
        String address = email.getText().trim();
        String secret = password.getText();
        if (!address.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || secret.isBlank()) {
            feedback.setText("Adresse mail ou mot de passe invalide.");
            return;
        }
        Optional<User> result;
        // Le bannissement est distingué d’un simple échec d’authentification.
        try {
            result = AppConfig.AUTH.login(address, secret);
        } catch (AccountBannedException e) {
            feedback.setText("Votre compte a été banni par un administrateur. Vous ne pouvez plus vous connecter.");
            return;
        }
        if (result.isEmpty()) {
            feedback.setText("Adresse mail ou mot de passe incorrect.");
            return;
        }
        // Enregistre la session avant de charger une vue qui utilise le profil.
        AppConfig.session(result.get());
        NavigationManager.go(result.get().admin() ? "admin" : "menu");
    }

    @FXML
    private void switchView() {
        NavigationManager.go("register");
    }
}
