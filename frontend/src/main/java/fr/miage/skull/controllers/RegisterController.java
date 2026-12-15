package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Gère le formulaire d’inscription et ouvre une session après validation.
 */
public class RegisterController {

    @FXML
    private Button boutonSoumettre, boutonChanger;
    @FXML
    private TextField courriel;
    @FXML
    private TextField pseudo;
    @FXML
    private PasswordField motDePasse;
    @FXML
    private Label retourUtilisateur;
    @FXML
    private PasswordField confirmation;

    @FXML
    private void soumettre() {
        String choisi = pseudo.getText().trim();
        if (choisi.isBlank()) {
            retourUtilisateur.setText("Choisissez un pseudo.");
            return;
        }
        String adresse = courriel.getText().trim();
        String motDePasseSaisi = motDePasse.getText();
        if (!adresse.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || motDePasseSaisi.isBlank()) {
            retourUtilisateur.setText("Adresse mail ou mot de passe invalide.");
            return;
        }
        if (!motDePasseSaisi.equals(confirmation.getText()) || motDePasseSaisi.length() < 8) {
            retourUtilisateur.setText("Vérifiez la confirmation et les " + 8 + " caractères minimum.");
            return;
        }
        if (!motDePasseSaisi.codePoints().anyMatch(Character::isUpperCase)
                || !motDePasseSaisi.codePoints().anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c))) {
            retourUtilisateur.setText("Le mot de passe doit contenir une majuscule et un caractère spécial.");
            return;
        }
        occupe(true);
        retourUtilisateur.setText("Inscription en cours…");
        Background.executer(() -> AppConfig.AUTHENTIFICATION.inscrire(adresse, choisi, motDePasseSaisi), resultat -> {
            occupe(false);
            if (resultat.isEmpty()) {
                retourUtilisateur.setText("Adresse mail ou pseudo déjà utilisé ou réservé.");
                return;
            }
            if (AppConfig.MODE_API) {
                new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION,
                        "Compte créé. Connectez-vous avec votre pseudo et votre mot de passe.").showAndWait();
                NavigationManager.aller("login");
            } else {
                AppConfig.session(resultat.get());
                NavigationManager.aller("menu");
            }
        }, erreur -> {
            occupe(false);
            retourUtilisateur.setText(erreur.getMessage());
        });
    }

    private void occupe(boolean valeur) {
        boutonSoumettre.setDisable(valeur);
        boutonChanger.setDisable(valeur);
    }

    @FXML
    private void changerVue() {
        NavigationManager.aller("login");
    }
}
