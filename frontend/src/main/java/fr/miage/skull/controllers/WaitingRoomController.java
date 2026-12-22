package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.services.api.ApiPartieSocket;
import fr.miage.skull.utils.Background;
import fr.miage.skull.utils.NavigationManager;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Affiche la salle et applique les notifications du serveur en mode API.
 * Le mode mock conserve sa simulation locale.
 */
public class WaitingRoomController {
    private static CreatedGame selection;
    private static ApiPartieSocket connexionSelectionnee;

    public static void selectionner(CreatedGame partie) {
        selectionner(partie, null);
    }

    public static void selectionner(CreatedGame partie, ApiPartieSocket connexion) {
        selection = partie;
        connexionSelectionnee = connexion;
    }

    @FXML
    private Label idPartie, nombre, statut;
    @FXML
    private ProgressBar progression;
    @FXML
    private TilePane emplacements;
    @FXML
    private Button simuler, demarrer, quitter, actualiser;

    private final List<String> participants = new ArrayList<>();
    private final List<ApiPartieSocket.Notification> notificationsEnAttente = new ArrayList<>();
    private final List<ApiPartieSocket.Notification> notificationsJeu = new ArrayList<>();
    private CreatedGame partie;
    private ApiPartieSocket connexion;
    private boolean vueActive;
    private boolean connexionActive;
    private boolean actualisationEnCours;
    private boolean departEnCours;
    private boolean lancementProgramme;
    private boolean partieDemarree;
    private boolean premiereMancheRecue;
    private boolean connexionTransmise;
    private boolean demarrageInterrompu;
    private boolean inscriptionNecessaire;
    private boolean attenteDemarrageExpiree;
    private final PauseTransition delaiDemarrage = new PauseTransition(Duration.seconds(12));
    private long numeroConnexion;
    private String messageConnexion;

    @FXML
    private void initialize() {
        partie = selection;
        selection = null;
        ApiPartieSocket connexionPrealable = connexionSelectionnee;
        connexionSelectionnee = null;
        if (partie == null) {
            statut.setText("Aucune partie sélectionnée.");
            simuler.setDisable(true);
            actualiser.setDisable(true);
            quitter.setDisable(true);
            return;
        }

        vueActive = true;
        participants.addAll(partie.pseudoJoueurs());
        // Après la création API, seuls les bots sont inscrits. La recherche, elle,
        // transmet une partie que le joueur a déjà rejointe. Le mock inscrit le créateur.
        inscriptionNecessaire = AppConfig.MODE_API && !participants.contains(AppConfig.pseudo());
        idPartie.setText(String.valueOf(partie.id()));
        simuler.setVisible(!AppConfig.MODE_API);
        simuler.setManaged(!AppConfig.MODE_API);
        actualiser.setVisible(AppConfig.MODE_API);
        actualiser.setManaged(AppConfig.MODE_API);
        demarrer.setVisible(false);
        demarrer.setManaged(false);

        // En quittant cette vue, ne plus recevoir les notifications de cette partie.
        emplacements.sceneProperty().addListener((observable, ancienneScene, nouvelleScene) -> {
            if (ancienneScene != null && nouvelleScene == null) fermerConnexion();
        });

        if (AppConfig.MODE_API) {
            delaiDemarrage.setOnFinished(evenement -> {
                if (!vueActive || departEnCours || premiereMancheRecue) return;
                attenteDemarrageExpiree = true;
                afficher();
            });
            if (connexionPrealable != null && !connexionPrealable.estFermee()) {
                connexion = connexionPrealable;
                connexionActive = true;
                ecouterConnexion();
                if (!premiereMancheRecue) consulterServeur();
            } else connecter();
        }
        afficher();
    }

    private void afficher() {
        participants.sort(Comparator.comparing((String joueur) -> !joueur.equals(AppConfig.pseudo()))
                .thenComparing(Comparator.naturalOrder()));
        emplacements.getChildren().clear();
        for (int i = 0; i < partie.nbJoueurs(); i++) {
            boolean occupe = i < participants.size();
            String nom = occupe ? participants.get(i) : "En attente…";
            var etiquette = new Label(nom);
            etiquette.setWrapText(true);
            etiquette.getStyleClass().add("history-player-name");
            String texte = !occupe ? "Place libre" : nom.equals(AppConfig.pseudo()) ? "Vous" : "Participant";
            if (occupe && partie.pseudosIA().contains(nom)) texte = "IA";
            var legende = new Label(texte);
            legende.getStyleClass().add("history-caption");
            var slot = new VBox(8, etiquette, legende);
            slot.setAlignment(Pos.CENTER);
            slot.getStyleClass().add("lobby-slot");
            emplacements.getChildren().add(slot);
        }
        nombre.setText(participants.size() + " / " + partie.nbJoueurs());
        progression.setProgress((double) participants.size() / partie.nbJoueurs());
        boolean complet = participants.size() >= partie.nbJoueurs();
        simuler.setDisable(complet || AppConfig.MODE_API);

        if (AppConfig.MODE_API) {
            actualiserDelaiDemarrage(complet);
            if (messageConnexion != null) statut.setText(messageConnexion);
            else if (demarrageInterrompu) statut.setText("Démarrage interrompu — état complet du jeu indisponible.");
            else if (inscriptionNecessaire) statut.setText("Inscription à la partie…");
            else if (attenteDemarrageExpiree) statut.setText("Première manche non reçue — impossible de démarrer sans l'état du serveur.");
            else if (partieDemarree) statut.setText("Début de partie reçu — attente de la première manche…");
            else if (complet) statut.setText("Salle complète — en attente de la confirmation du serveur.");
            else statut.setText("En attente des joueurs — connexion WebSocket active.");
            return;
        }

        statut.setText(complet ? "Salle complète : lancement automatique…" : "En attente des joueurs — simulation locale.");
        if (complet && !lancementProgramme) {
            lancementProgramme = true;
            quitter.setDisable(true);
            if (emplacements.getScene() == null) {
                emplacements.sceneProperty().addListener((observable, ancienneScene, nouvelleScene) -> {
                    if (nouvelleScene != null) programmerLancement();
                });
            } else programmerLancement();
        }
    }

    // Une salle complète doit recevoir DEBUT_MANCHE ; ne pas supposer que la partie a commencé.
    private void actualiserDelaiDemarrage(boolean complet) {
        if (!complet || inscriptionNecessaire || premiereMancheRecue || !connexionActive || demarrageInterrompu) {
            delaiDemarrage.stop();
            attenteDemarrageExpiree = false;
        } else if (!actualisationEnCours && !attenteDemarrageExpiree
                && delaiDemarrage.getStatus() != Animation.Status.RUNNING) {
            delaiDemarrage.playFromStart();
        }
    }

    private void connecter() {
        if (connexion != null) connexion.close();
        connexionActive = false;
        messageConnexion = "Connexion à la salle en temps réel…";
        actualiser.setDisable(true);

        connexion = new ApiPartieSocket(AppConfig.HTTP_JEUX, partie.id());
        ecouterConnexion();
        ApiPartieSocket connexionCourante = connexion;
        connexion.connecter().thenRun(() -> Platform.runLater(() -> {
            if (!vueActive || departEnCours || connexion != connexionCourante || connexionCourante.estFermee()) return;
            connexionActive = true;
            messageConnexion = null;
            // Le serveur peut lancer la première manche dès l'inscription du créateur.
            // On envoie donc le PATCH seulement après l'envoi du SUBSCRIBE.
            chargerServeur(inscriptionNecessaire);
        }));
    }

    private void ecouterConnexion() {
        long numero = ++numeroConnexion;
        connexion.ecouter(notification -> {
            if (numero == numeroConnexion) recevoir(notification);
        }, message -> {
            if (numero == numeroConnexion) erreurConnexion(message);
        });
    }

    private void recevoir(ApiPartieSocket.Notification notification) {
        if (!vueActive || departEnCours) return;
        if (actualisationEnCours) notificationsEnAttente.add(notification);
        else {
            appliquer(notification);
            afficher();
        }
    }

    private void appliquer(ApiPartieSocket.Notification notification) {
        if (demarrageInterrompu) return;
        if (premiereMancheRecue) {
            notificationsJeu.add(notification);
            return;
        }
        switch (notification.type()) {
            case "JOUEUR_REJOINT", "JOUEUR_QUITTE" -> {
                String pseudo = notification.donnees().path("pseudo").asText("");
                if (pseudo.isBlank()) {
                    messageConnexion = "Notification incomplète : pseudo absent. Actualisez la salle.";
                    return;
                }
                if ("JOUEUR_REJOINT".equals(notification.type())) {
                    if (!participants.contains(pseudo)) participants.add(pseudo);
                } else participants.remove(pseudo);
            }
            case "DEBUT_PARTIE" -> partieDemarree = true;
            case "DEBUT_MANCHE" -> {
                partieDemarree = true;
                premiereMancheRecue = true;
                delaiDemarrage.stop();
                notificationsJeu.add(notification);
                // Si une arrivée a été manquée, récupérer la liste avant de dessiner le plateau.
                if (participants.size() != partie.nbJoueurs() && !actualisationEnCours) consulterServeur();
                else programmerLancementApi();
            }
            case "TUILE_POSEE", "PROCHAIN_JOUEUR", "ENCHERIR", "JOUEUR_PASSE_TOUR",
                    "FIN_ENCHERE", "REVELATION", "MANCHE_TERMINEE", "PARTIE_TERMINEE" -> {
                demarrageInterrompu = true;
                messageConnexion = "Des actions ont été reçues avant le début de manche : état initial manquant.";
            }
            default -> { /* Les autres notifications ne concernent pas cette vue. */ }
        }
    }

    private void programmerLancementApi() {
        if (lancementProgramme || demarrageInterrompu || !premiereMancheRecue
                || inscriptionNecessaire || actualisationEnCours
                || !participants.contains(AppConfig.pseudo())
                || participants.size() != partie.nbJoueurs()) return;
        lancementProgramme = true;
        Platform.runLater(() -> {
            if (!vueActive || departEnCours) return;
            if (connexion == null || connexion.estFermee()) {
                lancementProgramme = false;
                demarrageInterrompu = true;
                messageConnexion = "Connexion perdue au démarrage : état du jeu non récupérable.";
                afficher();
                return;
            }
            try {
                CreatedGame instantane = new CreatedGame(partie.id(), Set.copyOf(participants),
                        partie.nbJoueurs(), partie.nbIA(), partie.pseudosIA());
                // Même abonnement : aucune déconnexion entre les deux vues.
                connexionTransmise = true;
                GameController.selectionnerApi(instantane, connexion, List.copyOf(notificationsJeu));
                NavigationManager.aller("game");
            } catch (RuntimeException erreur) {
                connexionTransmise = false;
                connexion.close();
                connexionActive = false;
                lancementProgramme = false;
                demarrageInterrompu = true;
                messageConnexion = "Plateau inaccessible : " + erreur.getMessage();
                afficher();
            }
        });
    }

    private void erreurConnexion(String message) {
        if (!vueActive || departEnCours) return;
        connexionActive = false;
        if (partieDemarree || premiereMancheRecue) demarrageInterrompu = true;
        messageConnexion = message + " Utilisez Actualiser pour réessayer.";
        actualiser.setDisable(actualisationEnCours);
        afficher();
        // La consultation REST reste possible si les WebSockets sont indisponibles.
        consulterServeur();
    }

    @FXML
    private void actualiser() {
        if (!AppConfig.MODE_API || partie == null || actualisationEnCours || departEnCours) return;
        if (!connexionActive) {
            connecter();
            afficher();
        } else chargerServeur(inscriptionNecessaire);
    }

    private void consulterServeur() {
        chargerServeur(false);
    }

    private void chargerServeur(boolean inscrire) {
        if (actualisationEnCours || departEnCours) return;
        actualisationEnCours = true;
        actualiser.setDisable(true);
        quitter.setDisable(true);
        long id = partie.id();
        String pseudo = AppConfig.pseudo();
        Background.executer(() -> inscrire
                ? AppConfig.PARTIE.rejoindre(id, pseudo)
                : AppConfig.PARTIE.consulter(id), resultat -> {
            if (!vueActive || departEnCours) return;
            partie = resultat;
            participants.clear();
            participants.addAll(resultat.pseudoJoueurs());
            if (participants.contains(pseudo)) inscriptionNecessaire = false;
            if (connexionActive && !demarrageInterrompu) messageConnexion = null;
            terminerActualisation();
        }, erreur -> {
            if (!vueActive || departEnCours) return;
            messageConnexion = (inscrire ? "Inscription non confirmée : " : "Actualisation impossible : ")
                    + erreur.getMessage();
            terminerActualisation();
        });
    }

    private void terminerActualisation() {
        // Conserve les notifications reçues pendant l’appel REST.
        notificationsEnAttente.forEach(this::appliquer);
        notificationsEnAttente.clear();
        actualisationEnCours = false;
        actualiser.setDisable(false);
        quitter.setDisable(false);
        afficher();
        if (premiereMancheRecue) programmerLancementApi();
    }

    private void fermerConnexion() {
        vueActive = false;
        delaiDemarrage.stop();
        if (connexion != null && !connexionTransmise) connexion.close();
    }

    private void programmerLancement() {
        Platform.runLater(() -> {
            if (!vueActive || emplacements.getScene() == null || !lancementProgramme) return;
            try {
                GameController.selectionner(new CreatedGame(partie.id(), Set.copyOf(participants),
                        partie.nbJoueurs(), partie.nbIA(), partie.pseudosIA()));
                NavigationManager.aller("game");
            } catch (RuntimeException erreur) {
                lancementProgramme = false;
                quitter.setDisable(false);
                statut.setText("Lancement impossible : " + erreur.getMessage());
                erreur.printStackTrace();
            }
        });
    }

    @FXML
    private void simulerArrivee() {
        if (partie == null || AppConfig.MODE_API || participants.size() >= partie.nbJoueurs()) return;
        int numero = 1;
        while (participants.contains("Joueur simulé " + numero)) numero++;
        try {
            partie = AppConfig.PARTIE.rejoindre(partie.id(), "Joueur simulé " + numero);
            participants.clear();
            participants.addAll(partie.pseudoJoueurs());
            afficher();
        } catch (Exception erreur) {
            statut.setText(erreur.getMessage());
        }
    }

    @FXML
    private void copierId() {
        if (partie == null) return;
        var contenu = new ClipboardContent();
        contenu.putString(String.valueOf(partie.id()));
        Clipboard.getSystemClipboard().setContent(contenu);
    }

    @FXML
    private void quitter() {
        if (partie == null || departEnCours) return;
        if (AppConfig.MODE_API) {
            departEnCours = true;
            quitter.setDisable(true);
            actualiser.setDisable(true);
            long id = partie.id();
            String pseudo = AppConfig.pseudo();
            boolean verifierInscription = inscriptionNecessaire;
            Background.executer(() -> {
                // Une création peut réussir avant que le membre rejoigne la salle.
                // Ne pas demander le départ d'un joueur qui n'en fait pas partie.
                if (!verifierInscription || AppConfig.PARTIE.consulter(id).pseudoJoueurs().contains(pseudo)) {
                    AppConfig.PARTIE.quitter(id, pseudo);
                }
                return null;
            }, resultat -> {
                fermerConnexion();
                NavigationManager.aller("menu");
            }, erreur -> {
                if (!vueActive) return;
                departEnCours = false;
                if (connexion != null) connexion.close();
                connexionActive = false;
                actualisationEnCours = false;
                notificationsEnAttente.clear();
                quitter.setDisable(false);
                actualiser.setDisable(false);
                messageConnexion = "Départ impossible : " + erreur.getMessage();
                afficher();
            });
            return;
        }
        try {
            AppConfig.PARTIE.quitter(partie.id(), AppConfig.pseudo());
            NavigationManager.aller("menu");
        } catch (Exception erreur) {
            statut.setText("Départ impossible : " + erreur.getMessage());
        }
    }
}
