package fr.miage.skull.services.api;

import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.models.GameState;
import fr.miage.skull.models.Tile;
import fr.miage.skull.services.GamePlayService;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

/** Commandes REST du plateau et adaptation des notifications du serveur. */
public final class ApiGamePlayService implements GamePlayService {
    private final ApiClient client;
    private final long idPartie;
    private final Long idJoueur;
    private final String joueurLocal;
    private volatile Integer tuileEnAttente;
    private final ApiGameProjection projection;

    public ApiGamePlayService(ApiClient client, CreatedGame partie, String pseudo, Long idJoueur) {
        if (idJoueur == null) throw new IllegalStateException("Identifiant du membre absent du profil.");
        this.client = client;
        this.idPartie = partie.id();
        this.idJoueur = idJoueur;
        this.joueurLocal = pseudo;
        this.projection = new ApiGameProjection(partie, pseudo);
    }

    // Le serveur reste seul responsable de la validation des coups.
    private String envoyer(String chemin, String corps) {
        try {
            return client.requete("POST", "/api/game/parties/" + idPartie + chemin, corps, 200);
        } catch (Exception erreur) {
            throw new IllegalStateException(erreur.getMessage(), erreur);
        }
    }

    @Override public GameState etat() { return projection.etat(); }

    @Override public void poser(Tile tuile) {
        // Garder l'identifiant local permet au serveur de ne diffuser que le pseudo aux autres joueurs.
        int idTuile = projection.idTuile(tuile);
        tuileEnAttente = idTuile;
        envoyer("/tuiles?tuileId=" + idTuile, null);
    }

    @Override public void enchere(int valeur) {
        try {
            envoyer("/encheres", client.json.writeValueAsString(Map.of("joueurId", idJoueur, "valeur", valeur)));
        } catch (Exception erreur) {
            throw new IllegalStateException(erreur.getMessage(), erreur);
        }
    }

    @Override public void passer() {
        envoyer("/passerTour", null);
    }

    @Override public void retourner(String proprietaire) {
        envoyer("/revelations?revelerJoueur=" + ApiClient.pseudo(proprietaire), null);
    }

    @Override public void continuer() {
        // Le serveur démarre automatiquement la manche suivante.
    }

    @Override public void simulerAdversaire() {
        throw new UnsupportedOperationException("Les adversaires jouent via le serveur.");
    }

    public Integer pointsGagnes() { return projection.pointsGagnes(); }

    public Integer monnaieGagnee() { return projection.monnaieGagnee(); }

    public void recevoir(ApiPartieSocket.Notification notification) {
        JsonNode donnees = notification.donnees();
        switch (notification.type()) {
            case "DEBUT_MANCHE" -> projection.debutManche(pseudo(donnees, "pseudo"));
            case "PROCHAIN_JOUEUR" -> projection.prochainJoueur(pseudo(donnees, "pseudo"));
            case "TUILE_POSEE" -> {
                String auteur = pseudo(donnees, "pseudo");
                Integer idTuile = entier(donnees, "tuileId");
                if (auteur.equals(joueurLocal)) {
                    if (idTuile == null) idTuile = tuileEnAttente;
                    if (tuileEnAttente != null && !tuileEnAttente.equals(idTuile))
                        throw new IllegalStateException("Tuile confirmée différente du coup envoyé.");
                    projection.pose(auteur, idTuile);
                    tuileEnAttente = null;
                } else projection.pose(auteur, null);
            }
            case "ENCHERIR" -> projection.enchere(pseudo(donnees, "pseudo"), obligatoire(donnees, "nbEnchere"));
            case "JOUEUR_PASSE_TOUR" -> projection.passe(pseudo(donnees, "pseudo"));
            case "FIN_ENCHERE" -> projection.finEnchere(pseudo(donnees, "pseudo"));
            case "REVELATION" -> projection.revelation(donnees.path("pseudoReveler").asText(null),
                    obligatoire(donnees, "tuileId"));
            case "MANCHE_TERMINEE" -> {
                if (!donnees.path("aGagne").isBoolean()) throw new IllegalStateException("Résultat de manche absent.");
                projection.finManche(pseudo(donnees, "pseudoChallenger"), donnees.path("aGagne").asBoolean(),
                        entier(donnees, "tuilePerduId"));
            }
            case "PARTIE_TERMINEE" -> projection.finPartie(pseudo(donnees, "pseudo"),
                    entier(donnees, "pointGagne"), entier(donnees, "monnaiGagne"));
            case "JOUEUR_QUITTE" -> projection.depart(pseudo(donnees, "pseudo"));
            default -> { /* Une arrivée ou DEBUT_PARTIE n'est pas un coup. */ }
        }
    }

    private static String pseudo(JsonNode noeud, String champ) {
        String valeur = noeud.path(champ).asText("");
        if (valeur.isBlank()) throw new IllegalStateException("Notification incomplète : " + champ);
        return valeur;
    }

    private static Integer entier(JsonNode noeud, String champ) {
        JsonNode valeur = noeud.path(champ);
        return valeur.isIntegralNumber() && valeur.canConvertToInt() ? valeur.intValue() : null;
    }

    private static int obligatoire(JsonNode noeud, String champ) {
        Integer valeur = entier(noeud, champ);
        if (valeur == null) throw new IllegalStateException("Notification incomplète : " + champ);
        return valeur;
    }
}
