package fr.miage.skull.config;

import fr.miage.skull.models.User;
import fr.miage.skull.services.*;
import fr.miage.skull.services.api.*;
import fr.miage.skull.services.mock.*;

/**
 * Centralise les services et la session locale
 */
public final class AppConfig {
    // Le mode API est explicite : aucune bascule silencieuse vers le mock.
    public static final boolean MODE_API = "api".equalsIgnoreCase(System.getenv("SKULL_MODE"));
    // Les quatre services REST utilisent le même jeton obtenu à la connexion.
    private static final ApiClient.Session SESSION_HTTP = new ApiClient.Session();
    public static final ApiClient HTTP_JEUX = client("SKULL_GAME_URL", 8081);
    public static final ApiClient HTTP_JOUEURS = client("SKULL_PLAYER_URL", 8082);
    public static final ApiClient HTTP_BOUTIQUE = client("SKULL_MARKET_URL", 8083);
    public static final ApiClient HTTP_CLASSEMENT = client("SKULL_LADDER_URL", 8084);

    private static ApiClient client(String variable, int port) {
        return new ApiClient(System.getenv().getOrDefault(variable, "http://localhost:" + port), SESSION_HTTP);
    }

    // Les services mock partagent les mêmes signalements et bannissements en mémoire.
    public static final MockReportService SIGNALEMENTS_MOCK = new MockReportService();
    public static final ReportService SIGNALEMENTS = MODE_API ? new ApiReportService(HTTP_JOUEURS) : SIGNALEMENTS_MOCK;
    public static final HistoryService HISTORIQUE = MODE_API ? new ApiHistoryService(HTTP_CLASSEMENT, HTTP_JOUEURS) : new MockHistoryService(SIGNALEMENTS_MOCK);
    public static final PlayerService JOUEURS = MODE_API ? new ApiPlayerService(HTTP_CLASSEMENT) : new MockPlayerService();
    public static final AuthService AUTHENTIFICATION = MODE_API ? new ApiAuthService(HTTP_JOUEURS) : new MockAuthService(SIGNALEMENTS_MOCK);
    public static final MarketService BOUTIQUE = MODE_API ? new ApiMarketService(HTTP_BOUTIQUE) : new MockMarketService();
    public static final GameService PARTIE = MODE_API ? new ApiGameService(HTTP_JEUX) : new MockGameService();

    public static String pseudo() {
        return utilisateur == null ? "" : utilisateur.pseudo();
    }

    public static String identiteBoutique() {
        return pseudo();
    }

    // Session locale à cette instance ; null après déconnexion.
    private static User utilisateur;

    public static User utilisateur() {
        return utilisateur;
    }

    public static void session(User utilisateurCourant) {
        utilisateur = utilisateurCourant;
        if (utilisateurCourant == null) HTTP_JOUEURS.autorisation(null);
    }
}
