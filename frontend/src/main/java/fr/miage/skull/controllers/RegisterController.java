package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.utils.NavigationManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Gère le formulaire d’inscription et ouvre une session après validation. */
public class RegisterController {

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
        if (!motDePasseSaisi.equals(confirmation.getText()) || motDePasseSaisi.length() < 6) {
            retourUtilisateur.setText("Vérifiez la confirmation et les 6 caractères minimum.");
            return;
        }
        // Le service vérifie notamment l’unicité du mail et du pseudo.
        var resultat = AppConfig.AUTHENTIFICATION.inscrire(adresse, choisi, motDePasseSaisi);
        if (resultat.isEmpty()) {
            retourUtilisateur.setText("Adresse mail ou pseudo déjà utilisé ou réservé.");
            return;
        }
        AppConfig.session(resultat.get());
        NavigationManager.aller(resultat.get().administrateur() ? "admin" : "menu");
    }

    @FXML
    private void changerVue() {
        NavigationManager.aller("login");
    }
}
