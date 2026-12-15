package fr.miage.skull.controllers;

import fr.miage.skull.config.AppConfig;
import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.models.GamePhase;
import fr.miage.skull.models.GameState;
import fr.miage.skull.models.Tile;
import fr.miage.skull.services.GamePlayService;
import fr.miage.skull.services.mock.MockGamePlayService;
import fr.miage.skull.services.mock.MockGameService;
import fr.miage.skull.services.mock.MockPlayerService;
import fr.miage.skull.utils.NavigationManager;
import javafx.animation.PauseTransition;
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

import java.util.Set;

/**
 * Reconstruit les actions autorisées à partir de l’état public du moteur.
 */
public class GameController {
    // Transmission ponctuelle de la salle vers le contrôleur chargé par FXML.
    private static CreatedGame selection;

    public static void selectionner(CreatedGame partie) {
        selection = partie;
    }

    @FXML
    private Pane plateau;
    @FXML
    private Label entete;
    @FXML
    private FlowPane actions;
    private GamePlayService service;
    // Temporisation non bloquante des actions adverses, arrêtée en quittant la vue.
    private final PauseTransition temporisation = new PauseTransition(Duration.millis(1800));
    private int enchereProposee;
    private Set<String> pseudosIA = Set.of();

    @FXML
    private void initialize() {
        CreatedGame partie = selection;
        selection = null;
        if (partie == null || AppConfig.MODE_API) {
            entete.setText("Jeu indisponible");
            return;
        }
        service = new MockGamePlayService(partie, AppConfig.pseudo());
        if (AppConfig.PARTIE instanceof MockGameService simulation) pseudosIA = simulation.pseudosIA(partie.id());
        plateau.widthProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> dessinerPlateau());
        plateau.heightProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> dessinerPlateau());
        plateau.sceneProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> {
            if (nouvelleValeur == null) temporisation.stop();
        });
        temporisation.setOnFinished(evenement -> agir(service::simulerAdversaire));
        afficher();
    }

    private boolean estMonTour(GameState etat) {
        return etat.tour().equals(AppConfig.pseudo());
    }

    // Toute action passe par le moteur, puis déclenche un nouvel affichage.
    private void agir(Runnable action) {
        temporisation.stop();
        try {
            action.run();
            afficher();
        } catch (RuntimeException erreur) {
            entete.setText(erreur.getMessage());
        }
    }

    // Reconstruit le bandeau selon la phase et le joueur actif, sans modifier les règles.
    private void afficher() {
        GameState etat = service.etat();
        entete.setText("Manche " + etat.manche() + " — Partie " + etat.id());
        dessinerPlateau();
        actions.getChildren().clear();
        boolean monTour = estMonTour(etat);
        switch (etat.phase()) {
            case PREMIERE_TUILE, POSE -> {
                if (monTour) {
                    for (Tile tuile : etat.main())
                        actions.getChildren().add(boutonTuile(tuile, () -> agir(() -> service.poser(tuile))));
                    if (etat.phase() == GamePhase.POSE) commandesEnchere(etat);
                }
            }
            case ENCHERES -> {
                if (monTour) {
                    commandesEnchere(etat);
                    actions.getChildren().add(bouton("Se retirer", () -> agir(service::passer)));
                }
            }
            case DEFI -> {
                actions.getChildren().add(new Label("Tuiles découvertes : " + etat.tuilesRetournees().size() + " / " + etat.enchere()));
                for (Tile tuile : etat.tuilesRetournees()) actions.getChildren().add(new Label(symbole(tuile)));
            }
            case RESULTAT_MANCHE -> {
                if (etat.tuilePerdue() != null) {
                    Tile perdue = etat.tuilePerdue();
                    Label face = new Label(symbole(perdue));
                    face.getStyleClass().addAll("game-result-tile", "game-lost-tile");
                    Label type = new Label(perdue == Tile.CRANE ? "Crâne" : "Fleur");
                    VBox description = new VBox(3, new Label("Vous avez perdu une tuile"), type);
                    description.setAlignment(Pos.CENTER_LEFT);
                    actions.getChildren().addAll(description, face);
                }
                actions.getChildren().add(bouton("Continuer", () -> agir(service::continuer)));
            }
            case TERMINE -> {
                actions.getChildren().add(new Label("Tuiles découvertes : " + etat.tuilesRetournees().size() + " / " + etat.enchere()));
                for (Tile tuile : etat.tuilesRetournees()) {
                    Label face = new Label(symbole(tuile));
                    face.getStyleClass().add("game-result-tile");
                    actions.getChildren().add(face);
                }
                actions.getChildren().add(bouton("Retour au menu", this::sortir));
            }
        }
        actions.setVisible(!actions.getChildren().isEmpty());
        actions.setManaged(actions.isVisible());
        if (!monTour && etat.phase() != GamePhase.RESULTAT_MANCHE && etat.phase() != GamePhase.TERMINE)
            temporisation.playFromStart();
    }

    // Les bornes dépendent de la dernière enchère et des tuiles encore empilées.
    private void commandesEnchere(GameState etat) {
        int minimum = etat.enchere() + 1, maximum = etat.totalTuilesPosees();
        if (minimum > maximum) return;
        enchereProposee = minimum;
        Label valeur = new Label(String.valueOf(minimum));
        Button moins = bouton("−", () -> {
            enchereProposee = Math.max(minimum, enchereProposee - 1);
            valeur.setText("" + enchereProposee);
        });
        Button plus = bouton("+", () -> {
            enchereProposee = Math.min(maximum, enchereProposee + 1);
            valeur.setText("" + enchereProposee);
        });
        actions.getChildren().addAll(moins, valeur, plus, bouton(etat.enchere() == 0 ? "Enchérir" : "Surenchérir", () -> agir(() -> service.enchere(enchereProposee))));
    }

    private String symbole(Tile tuile) {
        return tuile == Tile.CRANE ? "☠" : "✿";
    }

    private Button bouton(String texte, Runnable action) {
        Button bouton = new Button(texte);
        bouton.getStyleClass().add("game-action");
        bouton.setOnAction(evenement -> action.run());
        return bouton;
    }

    private Button boutonTuile(Tile tuile, Runnable action) {
        Button bouton = bouton(symbole(tuile), action);
        bouton.getStyleClass().add("game-tile");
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
            default -> (estMonTour(etat) ? "À vous de jouer" : "Au tour de " + etat.tour()) + "\n" + etat.message();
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
            Label nom = new Label(joueur.pseudo() + (i == 0 ? " (vous)" : ""));
            nom.setMaxWidth(145);
            nom.setWrapText(true);
            Label statistiques = new Label(joueur.tuilesRestantes() + " tuiles · " + joueur.defisReussis() + "/2 défis");
            VBox placeJoueur = new VBox(3, nom, statistiques);
            placeJoueur.setAlignment(Pos.CENTER);
            placeJoueur.getStyleClass().add("game-seat");
            if (joueur.pseudo().equals(etat.tour())) placeJoueur.getStyleClass().add("game-active");
            if (joueur.tuilesRestantes() == 0 || joueur.retire()) placeJoueur.setOpacity(.65);
            if (i != 0 && !pseudosIA.contains(joueur.pseudo())) {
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
                boolean selectionnable = estMonTour(etat) && etat.pilesRetournables().contains(joueur.pseudo());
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
        Button pile = bouton("", () -> agir(() -> service.retourner(joueur.pseudo())));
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
        int points = gagne ? 20 : 10;
        int pieces = gagne ? 50 : 25;
        var utilisateur = AppConfig.utilisateur();
        var classement = new MockPlayerService().classement(utilisateur);
        long avant = 1 + classement.stream().filter(joueur -> !joueur.utilisateurCourant() && joueur.points() > utilisateur.points()).count();
        long apres = 1 + classement.stream().filter(joueur -> !joueur.utilisateurCourant() && joueur.points() > utilisateur.points() + points).count();
        Label titre = new Label(gagne ? "VICTOIRE" : "DÉFAITE");
        titre.getStyleClass().add("game-result-title");
        Label etiquettePoints = new Label("+ ◈ " + points + " points");
        etiquettePoints.getStyleClass().add("game-result-points");
        Label etiquettePieces = new Label("+ ◈ " + pieces + " pièces");
        etiquettePieces.getStyleClass().add("game-result-coins");
        Label note = new Label("Gains et classement simulés");
        note.getStyleClass().add("game-result-note");
        VBox resultat = new VBox(10, titre, new Label(gagne ? "Vous avez gagné" : etat.gagnant() + " a gagné"),
                new Label("Vous avez réussi " + defisReussis + "/2 défis"), etiquettePoints, etiquettePieces,
                new Label("CLASSEMENT"), new Label("#" + avant + " → #" + apres), note);
        resultat.setAlignment(Pos.CENTER);
        resultat.getStyleClass().add("game-result");
        resultat.setManaged(false);
        double largeurPanneau = Math.min(340, largeur * .45);
        double hauteurPanneau = Math.min(310, hauteur - 24);
        resultat.resizeRelocate(centreX - largeurPanneau / 2, centreY - hauteurPanneau / 2, largeurPanneau, hauteurPanneau);
        plateau.getChildren().add(resultat);
    }

    // Suspend la simulation pendant la saisie du motif de signalement.
    private void signaler(String joueur) {
        if (pseudosIA.contains(joueur) || AppConfig.pseudo().equals(joueur)) return;
        boolean enCours = temporisation.getStatus() == javafx.animation.Animation.Status.RUNNING;
        temporisation.pause();
        TextInputDialog dialogue = new TextInputDialog();
        dialogue.setHeaderText("Signaler " + joueur);
        dialogue.setContentText("Motif :");
        dialogue.showAndWait().filter(motif -> !motif.isBlank()).ifPresent(motif -> AppConfig.SIGNALEMENTS.soumettre(joueur, motif));
        if (enCours) temporisation.play();
    }

    @FXML
    private void quitter() {
        if (service == null || service.etat().phase() == GamePhase.TERMINE) {
            sortir();
            return;
        }
        temporisation.pause();
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION, "Quitter cette partie ? Vous serez considéré perdant.", ButtonType.YES, ButtonType.NO);
        if (alerte.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) sortir();
        else afficher();
    }

    private void sortir() {
        temporisation.stop();
        NavigationManager.aller("menu");
    }
}
