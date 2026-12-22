package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.models.GameHistory;
import fr.miage.skull.models.GamePhase;
import fr.miage.skull.models.GameState;
import fr.miage.skull.models.Tile;
import fr.miage.skull.services.GamePlayService;
import fr.miage.skull.services.api.ApiGamePlayService;
import fr.miage.skull.services.api.ApiPartieSocket;
import fr.miage.skull.utils.Background;
import fr.miage.skull.services.mock.MockGamePlayService;
import fr.miage.skull.services.mock.MockPlayerService;
import fr.miage.skull.utils.NavigationManager;
import fr.miage.skull.utils.SpriteTuile;
import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.util.Duration;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Reconstruit les actions autorisées à partir de l’état public du moteur.
 */
public class GameController {
    // Transmission ponctuelle de la salle vers le contrôleur chargé par FXML.
    private static CreatedGame selection;
    private static ApiPartieSocket connexionSelectionnee;
    private static List<ApiPartieSocket.Notification> notificationsInitiales = List.of();

    public static void selectionner(CreatedGame partie) {
        selection = partie;
        connexionSelectionnee = null;
        notificationsInitiales = List.of();
    }

    public static void selectionnerApi(CreatedGame partie, ApiPartieSocket connexion,
                                      List<ApiPartieSocket.Notification> notifications) {
        selection = partie;
        connexionSelectionnee = connexion;
        notificationsInitiales = notifications;
    }

    @FXML
    private Pane plateau;
    @FXML
    private Label entete;
    @FXML
    private FlowPane actions;
    private GamePlayService service;
    // Temporisation non bloquante des actions adverses en mode mock.
    private final PauseTransition temporisation = new PauseTransition(Duration.millis(1800));
    // En API, lire les notifications dans l'ordre reçu, sans ralentir le serveur.
    private static final Duration DELAI_ACTION_IA = Duration.millis(1500);
    private static final Duration DELAI_RESULTAT_IA = Duration.millis(1000);
    private final Queue<ApiPartieSocket.Notification> notificationsEnAttente = new ArrayDeque<>();
    private final PauseTransition temporisationApi = new PauseTransition(DELAI_ACTION_IA);
    private boolean lectureEnCours;

    private Set<String> pseudosIA = Set.of();
    private Integer setEquipe;
    private ApiGamePlayService serviceApi;
    private ApiPartieSocket connexion;
    private boolean vueActive;
    private boolean requeteEnCours;
    private boolean apiBloquee;
    private boolean departEnCours;
    private boolean signalementEnCours;
    private String notificationAttendue;
    private String erreurApi;
    private final PauseTransition delaiConfirmation = new PauseTransition(Duration.seconds(8));

    @FXML
    private void initialize() {
        CreatedGame partie = selection;
        selection = null;
        connexion = connexionSelectionnee;
        connexionSelectionnee = null;
        var notifications = notificationsInitiales;
        notificationsInitiales = List.of();
        if (partie == null || (AppConfig.MODE_API && connexion == null)) {
            entete.setText("Jeu indisponible");
            return;
        }

        vueActive = true;
        entete.setWrapText(true);
        entete.setMaxWidth(620);
        pseudosIA = partie.pseudosIA();
        // L'apparence personnelle vient du profil en API et de la boutique en mock.
        if (AppConfig.MODE_API) {
            setEquipe = AppConfig.utilisateur().setEquipe();
            serviceApi = new ApiGamePlayService(AppConfig.HTTP_JEUX, partie, AppConfig.pseudo());
            service = serviceApi;
        } else {
            setEquipe = AppConfig.BOUTIQUE.equipe(AppConfig.identiteBoutique());
            service = new MockGamePlayService(partie, AppConfig.pseudo());
        }

        plateau.widthProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> dessinerPlateau());
        plateau.heightProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> dessinerPlateau());
        plateau.sceneProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> {
            if (ancienneValeur != null && nouvelleValeur == null) fermerJeu();
        });
        if (serviceApi != null) {
            delaiConfirmation.setOnFinished(e -> {
                if (notificationAttendue != null) bloquerApi("Confirmation du serveur non reçue.");
            });
            temporisationApi.setOnFinished(e -> appliquerNotificationDifferee());
            notifications.forEach(this::recevoir);
            connexion.ecouter(this::recevoir, this::bloquerApi);
        } else {
            temporisation.setOnFinished(evenement -> agir(service::simulerAdversaire));
        }
        afficher();
    }

    private boolean estMonTour(GameState etat) {
        return AppConfig.pseudo().equals(etat.tour());
    }

    private boolean commandeBloquee() {
        return serviceApi != null && (apiBloquee || requeteEnCours || notificationAttendue != null
                || departEnCours || lectureEnCours || !notificationsEnAttente.isEmpty());
    }

    private void recevoir(ApiPartieSocket.Notification notification) {
        if (!vueActive || apiBloquee) return;

        // Confirmer la réception du coup local sans attendre sa lecture à l'écran.
        // La file d'attente et la requête REST continuent de bloquer les commandes.
        notificationsEnAttente.add(notification);
        if (notification.type().equals(notificationAttendue)
                && AppConfig.pseudo().equals(notification.donnees().path("pseudo").asText(""))) {
            notificationAttendue = null;
            delaiConfirmation.stop();
        }

        traiterNotifications();
    }

    private boolean estActionIA(ApiPartieSocket.Notification notification) {
        // Pour REVELATION, pseudo est le challenger, pas le propriétaire de la pile.
        String auteur = notification.donnees().path("pseudo").asText("");
        return pseudosIA.contains(auteur) && switch (notification.type()) {
            case "TUILE_POSEE", "ENCHERIR", "JOUEUR_PASSE_TOUR", "REVELATION" -> true;
            default -> false;
        };
    }

    private Duration delaiAffichage(ApiPartieSocket.Notification notification) {
        if (estActionIA(notification)) return DELAI_ACTION_IA;

        // Garder visible la dernière révélation, puis le résultat d'un défi IA,
        // avant que les notifications de transition effacent le plateau.
        GameState etat = service.etat();
        String challenger = etat.encherisseur();
        if (challenger != null && pseudosIA.contains(challenger)) {
            if ("MANCHE_TERMINEE".equals(notification.type())
                    || (etat.phase() == GamePhase.RESULTAT_MANCHE
                    && Set.of("DEBUT_MANCHE", "PARTIE_TERMINEE").contains(notification.type()))) {
                return DELAI_RESULTAT_IA;
            }
        }
        return Duration.ZERO;
    }

    private void traiterNotifications() {
        if (!vueActive || apiBloquee || lectureEnCours) return;

        while (!notificationsEnAttente.isEmpty() && !apiBloquee) {
            Duration delai = delaiAffichage(notificationsEnAttente.peek());
            if (delai.greaterThan(Duration.ZERO)) {
                lectureEnCours = true;
                afficher();
                temporisationApi.setDuration(delai);
                temporisationApi.playFromStart();
                return;
            }

            appliquerNotification(notificationsEnAttente.remove());
        }
        afficher();
    }

    private void appliquerNotificationDifferee() {
        if (!vueActive || apiBloquee || !lectureEnCours) return;

        // La notification est retirée une seule fois après la pause.
        appliquerNotification(notificationsEnAttente.remove());
        lectureEnCours = false;
        traiterNotifications();
    }

    private void arreterLectureNotifications() {
        temporisationApi.stop();
        notificationsEnAttente.clear();
        lectureEnCours = false;
    }

    private void appliquerNotification(ApiPartieSocket.Notification notification) {
        GameState avant = service.etat();
        // Ces transitions peuvent arriver presque simultanément en fin de manche.
        // On trace leur ordre sans afficher les tuiles cachées ni les informations de connexion.
        if (Set.of("REVELATION", "MANCHE_TERMINEE", "DEBUT_MANCHE", "PARTIE_TERMINEE").contains(notification.type())) {
            System.out.printf("[Partie %d, manche %d, phase %s] %s : %s%n",
                    avant.id(), avant.manche(), avant.phase(), notification.type(), notification.donnees());
        }
        try {
            serviceApi.recevoir(notification);
        } catch (RuntimeException erreur) {
            String message = notification.type() + " (manche " + avant.manche() + ", phase "
                    + avant.phase() + ") : " + erreur.getMessage();
            System.err.println("Notification non appliquée : " + message);
            bloquerApi("État du jeu incomplet : " + message);
        }
    }

    // Sans état complet fourni par le serveur, on ne tente pas de rejouer un coup non confirmé.
    private void bloquerApi(String message) {
        if (!vueActive) return;
        apiBloquee = true;
        erreurApi = message + " — jeu suspendu.";
        delaiConfirmation.stop();
        arreterLectureNotifications();
        afficher();
    }

    // En mock l’action est locale. En API le plateau attend la notification, pas une simulation.
    private void agir(Runnable action) {
        agir(null, action);
    }

    private void agir(String typeAttendu, Runnable action) {
        temporisation.stop();
        if (serviceApi == null) {
            try {
                action.run();
                afficher();
            } catch (RuntimeException erreur) {
                entete.setText(erreur.getMessage());
            }
            return;
        }
        if (!vueActive || commandeBloquee()) return;
        requeteEnCours = true;
        notificationAttendue = typeAttendu;
        afficher();
        Background.executer(() -> {
            action.run();
            return null;
        }, resultat -> {
            if (!vueActive) return;
            requeteEnCours = false;
            if (notificationAttendue != null && !apiBloquee) delaiConfirmation.playFromStart();
            afficher();
        }, erreur -> {
            if (!vueActive) return;
            requeteEnCours = false;
            bloquerApi("Action non confirmée : " + erreur.getMessage());
        });
    }

    // Reconstruit le bandeau selon la phase et le joueur actif, sans modifier les règles.
    private void afficher() {
        GameState etat = service.etat();
        String statut = lectureEnCours || !notificationsEnAttente.isEmpty()
                ? ""
                : commandeBloquee() ? " — attente de confirmation" : "";
        entete.setText(erreurApi != null ? erreurApi : "Manche " + etat.manche() + " — Partie " + etat.id()
                + statut);
        dessinerPlateau();
        actions.getChildren().clear();
        boolean monTour = estMonTour(etat);
        switch (etat.phase()) {
            case PREMIERE_TUILE, POSE -> {
                if (monTour) {
                    for (Tile tuile : etat.main())
                        actions.getChildren().add(boutonTuile(tuile, () -> agir("TUILE_POSEE", () -> service.poser(tuile))));
                    if (etat.phase() == GamePhase.POSE) commandesEnchere(etat);
                }
            }
            case ENCHERES -> {
                if (monTour) {
                    commandesEnchere(etat);
                    actions.getChildren().add(bouton("Se retirer", () -> agir("JOUEUR_PASSE_TOUR", service::passer)));
                }
            }
            case DEFI -> {
                actions.getChildren().add(new Label("Tuiles découvertes : " + etat.tuilesRetournees().size() + " / " + etat.enchere()));
                afficherTuilesRetournees(etat);
            }
            case RESULTAT_MANCHE -> {
                if (etat.tuilePerdue() != null) {
                    Tile perdue = etat.tuilePerdue();
                    Label face = new Label(perdue.symbole());
                    face.getStyleClass().addAll("game-result-tile", "game-lost-tile");
                    SpriteTuile.appliquer(face, setEquipe, perdue, 52, false);
                    Label type = new Label(perdue.nom());
                    VBox description = new VBox(3, new Label("Vous avez perdu une tuile"), type);
                    description.setAlignment(Pos.CENTER_LEFT);
                    actions.getChildren().addAll(description, face);
                }
                if (serviceApi == null) actions.getChildren().add(bouton("Continuer", () -> agir(service::continuer)));
                else actions.getChildren().add(new Label("En attente de la suite de la partie…"));
            }
            case TERMINE -> {
                actions.getChildren().add(new Label("Tuiles découvertes : " + etat.tuilesRetournees().size() + " / " + etat.enchere()));
                afficherTuilesRetournees(etat);
                actions.getChildren().add(bouton("Retour au menu", this::quitter));
            }
        }
        actions.setVisible(!actions.getChildren().isEmpty());
        actions.setManaged(actions.isVisible());
        // Attendre la réponse REST du dernier coup avant de relire le profil au menu.
        actions.setDisable(etat.phase() == GamePhase.TERMINE ? requeteEnCours : commandeBloquee());
        if (serviceApi == null && !monTour && etat.phase() != GamePhase.RESULTAT_MANCHE && etat.phase() != GamePhase.TERMINE)
            temporisation.playFromStart();
    }

    // Les bornes dépendent de la dernière enchère et des tuiles encore empilées.
    private void commandesEnchere(GameState etat) {
        int minimum = etat.enchere() + 1, maximum = etat.totalTuilesPosees();
        if (minimum > maximum) return;
        var enchereProposee = new SimpleIntegerProperty(minimum);
        Label valeur = new Label();
        valeur.textProperty().bind(enchereProposee.asString());
        Button moins = bouton("−", () -> enchereProposee.set(Math.max(minimum, enchereProposee.get() - 1)));
        Button plus = bouton("+", () -> enchereProposee.set(Math.min(maximum, enchereProposee.get() + 1)));
        Button valider = bouton(etat.enchere() == 0 ? "Enchérir" : "Surenchérir", () -> {
            // Mémoriser le choix avant qu'agir() ne reconstruise le bandeau.
            int valeurChoisie = enchereProposee.get();
            agir("ENCHERIR", () -> service.enchere(valeurChoisie));
        });
        actions.getChildren().addAll(moins, valeur, plus, valider);
    }

    // Les révélations adverses restent génériques : leur set équipé n'est pas nécessaire.
    private void afficherTuilesRetournees(GameState etat) {
        for (GameState.TuileRetournee revelation : etat.tuilesRetournees()) {
            Tile tuile = revelation.tuile();
            Label face = new Label(tuile.symbole());
            face.getStyleClass().add("game-result-tile");
            if (revelation.personnelle()) SpriteTuile.appliquer(face, setEquipe, tuile, 44, true);
            actions.getChildren().add(face);
        }
    }

    private Button bouton(String texte, Runnable action) {
        Button bouton = new Button(texte);
        bouton.getStyleClass().add("game-action");
        bouton.setOnAction(evenement -> action.run());
        return bouton;
    }

    private Button boutonTuile(Tile tuile, Runnable action) {
        Button bouton = bouton(tuile.symbole(), action);
        bouton.getStyleClass().add("game-tile");
        SpriteTuile.appliquer(bouton, setEquipe, tuile, 58, true);
        return bouton;
    }

    // Recalcule le plateau à chaque changement de taille ou d’état.
    private void dessinerPlateau() {
        if (service == null || plateau.getWidth() < 1 || plateau.getHeight() < 1) return;
        GameState etat = service.etat();
        plateau.getChildren().clear();
        double largeur = plateau.getWidth(), hauteur = plateau.getHeight(), centreX = largeur / 2, centreY = hauteur / 2;
        double rayonX = Math.max(50, centreX - 92), rayonY = Math.max(50, centreY - 65);
        Ellipse table = new Ellipse(centreX, centreY, rayonX * .83, rayonY * .80);
        table.getStyleClass().add("game-table");
        plateau.getChildren().add(table);
        Ellipse interieur = new Ellipse(centreX, centreY, rayonX * .64, rayonY * .60);
        interieur.getStyleClass().add("game-table-inner");
        plateau.getChildren().add(interieur);
        String message = switch (etat.phase()) {
            case TERMINE ->
                    etat.gagnant().equals(AppConfig.pseudo()) ? "VICTOIRE" : "DÉFAITE — " + etat.gagnant() + " gagne";
            case RESULTAT_MANCHE -> etat.message();
            default -> (etat.tour().isBlank() ? "En attente du serveur" : estMonTour(etat) ? "À vous de jouer" : "Au tour de " + etat.tour()) + "\n" + etat.message();
        };
        Label centre = new Label(message);
        centre.setWrapText(true);
        centre.setAlignment(Pos.CENTER);
        centre.getStyleClass().add("game-message");
        centre.setManaged(false);
        centre.resizeRelocate(centreX - rayonX * .48, centreY - 38, rayonX * .96, 76);
        if (etat.phase() != GamePhase.TERMINE) plateau.getChildren().add(centre);
        // Répartition angulaire : le joueur local est le premier et reste en bas.
        int nombre = etat.joueurs().size();
        for (int i = 0; i < nombre; i++) {
            GameState.Player joueur = etat.joueurs().get(i);
            double angle = 2 * Math.PI * i / nombre;
            double directionX = Math.sin(angle), directionY = Math.cos(angle);
            Label nom = new Label(joueur.pseudo() + (i == 0 ? " (vous)" :
                    serviceApi != null && pseudosIA.contains(joueur.pseudo()) ? " (IA)" : ""));
            nom.setMaxWidth(145);
            nom.setWrapText(true);
            String tuiles = joueur.tuilesRestantes() == 0 ? "Éliminé" : joueur.tuilesRestantes() + " tuiles";
            Label statistiques = new Label(tuiles + " · " + joueur.defisReussis() + "/2 défis");
            VBox placeJoueur = new VBox(3, nom, statistiques);
            placeJoueur.setAlignment(Pos.CENTER);
            placeJoueur.getStyleClass().add("game-seat");
            if (joueur.pseudo().equals(etat.tour())) placeJoueur.getStyleClass().add("game-active");
            if (joueur.tuilesRestantes() == 0 || joueur.retire()) placeJoueur.setOpacity(.65);
            if (!AppConfig.pseudo().equalsIgnoreCase(joueur.pseudo()) && !pseudosIA.contains(joueur.pseudo())) {
                Button signaler = bouton("Signaler", () -> signaler(joueur.pseudo()));
                signaler.getStyleClass().add("game-report");
                signaler.setVisible(false);
                placeJoueur.hoverProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> signaler.setVisible(nouvelleValeur));
                placeJoueur.getChildren().add(signaler);
            }
            placeJoueur.setManaged(false);
            placeJoueur.resizeRelocate(centreX + rayonX * directionX - 78, centreY + rayonY * directionY - 39, 156, 78);
            plateau.getChildren().add(placeJoueur);
            if (joueur.tuilesPosees() > 0) {
                boolean selectionnable = !commandeBloquee() && estMonTour(etat) && etat.pilesRetournables().contains(joueur.pseudo());
                Button pile = boutonPile(joueur, selectionnable);
                pile.setManaged(false);
                pile.resizeRelocate(centreX + rayonX * .57 * directionX - 36, centreY + rayonY * .55 * directionY - 32, 72, 64);
                plateau.getChildren().add(pile);
            }
            if (joueur.pseudo().equals(etat.encherisseur())) {
                Label enchere = new Label(etat.enchere() + " !");
                enchere.getStyleClass().add("game-bid");
                enchere.setTextFill(Color.web("#49221f"));
                enchere.setStyle("-fx-text-fill: #49221f; -fx-font-weight: bold;");
                // Décale la bulle tangentiellement à la pile et vers le centre.
                // Elle reste sur le plateau, à distance du panneau du joueur.
                double positionPileX = centreX + rayonX * .57 * directionX;
                double positionPileY = centreY + rayonY * .55 * directionY;
                double positionEnchereX = positionPileX - 18 * directionX + 44 * directionY;
                double positionEnchereY = positionPileY - 18 * directionY - 44 * directionX;
                enchere.setManaged(false);
                enchere.setMouseTransparent(true);
                enchere.resizeRelocate(positionEnchereX - 20, positionEnchereY - 15, 40, 30);
                plateau.getChildren().add(enchere);
            }
        }
        if (etat.phase() == GamePhase.TERMINE) afficherResultat(etat, centreX, centreY, largeur, hauteur);
    }

    /**
     * Une pile ne montre que le dos des tuiles, jamais leur contenu secret.
     */
    private Button boutonPile(GameState.Player joueur, boolean selectionnable) {
        Pane graphique = new Pane();
        graphique.setMinSize(60, 56);
        graphique.setPrefSize(60, 56);
        graphique.setMaxSize(60, 56);
        for (int i = 0; i < joueur.tuilesPosees(); i++) {
            double x = 26 + i * 3, y = 34 - i * 4;
            Circle disque = new Circle(x, y, 21);
            disque.getStyleClass().add("game-disc");
            Circle anneau = new Circle(x, y, 16);
            anneau.getStyleClass().add("game-disc-ring");
            graphique.getChildren().addAll(disque, anneau);
        }
        Button pile = bouton("", () -> agir("REVELATION", () -> service.retourner(joueur.pseudo())));
        pile.setGraphic(graphique);
        pile.setAccessibleText(joueur.pseudo() + " : " + joueur.tuilesPosees() + " tuiles");
        pile.setTooltip(new Tooltip(joueur.tuilesPosees() + " tuile(s) posée(s)"));
        pile.getStyleClass().add("game-pile");
        if (selectionnable) pile.getStyleClass().add("game-pile-selectable");
        pile.setDisable(!selectionnable);
        return pile;
    }

    /**
     * Résultat de démonstration : les gains ne sont pas encore enregistrés.
     */
    private void afficherResultat(GameState etat, double centreX, double centreY, double largeur, double hauteur) {
        boolean gagne = AppConfig.pseudo().equals(etat.gagnant());
        int defisReussis = etat.joueurs().stream().filter(joueur -> joueur.pseudo().equals(AppConfig.pseudo()))
                .mapToInt(GameState.Player::defisReussis).findFirst().orElse(0);
        Label titre = new Label(gagne ? "VICTOIRE" : "DÉFAITE");
        titre.getStyleClass().add("game-result-title");
        VBox resultat = new VBox(10, titre, new Label(gagne ? "Vous avez gagné" : etat.gagnant() + " a gagné"),
                new Label("Vous avez réussi " + defisReussis + "/2 défis"));

        if (serviceApi != null) {
            // Les deux récompenses sont fournies par la notification de fin de partie.
            Integer points = serviceApi.pointsGagnes();
            Integer monnaie = serviceApi.monnaieGagnee();
            if (gagne && points != null) {
                Label etiquettePoints = new Label("+ ◈ " + points + " points");
                etiquettePoints.getStyleClass().add("game-result-points");
                resultat.getChildren().add(etiquettePoints);
            }
            if (gagne && monnaie != null) {
                Label pieces = new Label("+ ◈ " + monnaie + " pièces");
                pieces.getStyleClass().add("game-result-coins");
                resultat.getChildren().add(pieces);
            }
        } else {
            int points = gagne ? 20 : 10;
            int pieces = gagne ? 50 : 25;
            var utilisateur = AppConfig.utilisateur();
            var classement = new MockPlayerService().classement(utilisateur);
            long avant = 1 + classement.stream().filter(j -> !j.utilisateurCourant() && j.points() > utilisateur.points()).count();
            long apres = 1 + classement.stream().filter(j -> !j.utilisateurCourant() && j.points() > utilisateur.points() + points).count();
            Label etiquettePoints = new Label("+ ◈ " + points + " points");
            etiquettePoints.getStyleClass().add("game-result-points");
            Label etiquettePieces = new Label("+ ◈ " + pieces + " pièces");
            etiquettePieces.getStyleClass().add("game-result-coins");
            Label note = new Label("Gains et classement simulés");
            note.getStyleClass().add("game-result-note");
            resultat.getChildren().addAll(etiquettePoints, etiquettePieces, new Label("CLASSEMENT"),
                    new Label("#" + avant + " → #" + apres), note);
        }
        resultat.setAlignment(Pos.CENTER);
        resultat.getStyleClass().add("game-result");
        resultat.setManaged(false);
        double largeurPanneau = Math.min(340, largeur * .45);
        double hauteurPanneau = Math.min(310, hauteur - 24);
        resultat.resizeRelocate(centreX - largeurPanneau / 2, centreY - hauteurPanneau / 2, largeurPanneau, hauteurPanneau);
        plateau.getChildren().add(resultat);
    }

    // Réutilise le même signalement que l'historique, en mock comme en API.
    private void signaler(String joueur) {
        if (!vueActive || signalementEnCours || pseudosIA.contains(joueur)) return;
        var utilisateur = AppConfig.utilisateur();
        var participant = new GameHistory.Participant(joueur, true);
        if (!participant.peutEtreSignalePar(utilisateur)) return;

        // Seule la simulation locale est suspendue ; le serveur continue à jouer en API.
        boolean enCours = temporisation.getStatus() == javafx.animation.Animation.Status.RUNNING;
        temporisation.pause();
        signalementEnCours = true;
        TextInputDialog dialogue = new TextInputDialog();
        dialogue.setHeaderText("Signaler " + joueur);
        dialogue.setContentText("Motif :");
        var motif = dialogue.showAndWait().filter(texte -> !texte.isBlank());
        if (enCours && vueActive) temporisation.play();

        if (motif.isEmpty() || !vueActive) {
            signalementEnCours = false;
            return;
        }

        Background.executer(() -> {
            AppConfig.HISTORIQUE.signaler(utilisateur, participant, motif.get().trim());
            return null;
        }, resultat -> {
            signalementEnCours = false;
            if (vueActive) new Alert(Alert.AlertType.INFORMATION, "Signalement enregistré.").showAndWait();
        }, erreur -> {
            signalementEnCours = false;
            if (vueActive) new Alert(Alert.AlertType.ERROR,
                    "Signalement impossible : " + erreur.getMessage()).showAndWait();
        });
    }

    @FXML
    private void quitter() {
        if (departEnCours) return;
        if (requeteEnCours) {
            entete.setText("Attendez la réponse du serveur avant de quitter.");
            return;
        }
        if (service == null || service.etat().phase() == GamePhase.TERMINE) {
            sortir();
            return;
        }
        temporisation.pause();
        String question = serviceApi == null ? "Quitter cette partie ? Vous serez considéré perdant."
                : "Quitter cette partie ?";
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        if (alerte.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            afficher();
            return;
        }
        if (serviceApi == null) {
            sortir();
        } else {
            departEnCours = true;
            afficher();
            long id = service.etat().id();
            String pseudo = AppConfig.pseudo();
            Background.executer(() -> {
                AppConfig.PARTIE.quitter(id, pseudo);
                return null;
            }, resultat -> sortir(), erreur -> {
                if (!vueActive) return;
                departEnCours = false;
                erreurApi = "Départ non confirmé : " + erreur.getMessage();
                afficher();
            });
        }
    }

    private void fermerJeu() {
        vueActive = false;
        temporisation.stop();
        delaiConfirmation.stop();
        arreterLectureNotifications();
        if (connexion != null) connexion.close();
    }

    private void sortir() {
        fermerJeu();
        NavigationManager.aller("menu");
    }
}
