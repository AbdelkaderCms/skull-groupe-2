package fr.miage.skull.config;

import fr.miage.skull.models.User;
import fr.miage.skull.services.*;
import fr.miage.skull.services.api.ApiClient;
import fr.miage.skull.services.api.ApiGameService;
import fr.miage.skull.services.api.ApiMarketService;
import fr.miage.skull.services.mock.*;

/** Centralise les services et la session locale ; seuls le catalogue et la création utilisent actuellement le mode API. */
public final class AppConfig {
    // Le même service est partagé par l’authentification et l’historique pour appliquer les bans.
    public static final ReportService REPORTS = new MockReportService();
    public static final AuthService AUTH = new MockAuthService(REPORTS);
    public static final PlayerService PLAYERS = new MockPlayerService();
    public static final HistoryService HISTORY = new MockHistoryService(REPORTS);
    // Le mode API est explicite : aucune bascule silencieuse vers le mock.
    public static final boolean API_MODE = "api".equalsIgnoreCase(System.getenv("SKULL_MODE"));
    public static final ApiClient HTTP = new ApiClient(System.getenv().getOrDefault("SKULL_API_URL", "http://localhost:8080"));
    public static final MarketService MARKET = API_MODE ? new ApiMarketService(HTTP) : new MockMarketService();
    public static final GameService GAME = API_MODE ? new ApiGameService(HTTP) : new MockGameService();

    public static String pseudo() {
        return user == null ? "" : user.pseudo();
    }

    public static String marketIdentity() {
        return pseudo();
    }

    // Session locale à cette instance ; null après déconnexion.
    private static User user;

    public static User user() {
        return user;
    }

    public static void session(User currentUser) {
        user = currentUser;
    }
}
