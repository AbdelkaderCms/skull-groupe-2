package fr.miage.skull.config;

import fr.miage.skull.models.User;
import fr.miage.skull.services.*;
import fr.miage.skull.services.api.ApiClient;
import fr.miage.skull.services.api.ApiAuthService;
import fr.miage.skull.services.api.ApiGameService;
import fr.miage.skull.services.api.ApiMarketService;
import fr.miage.skull.services.mock.*;

/** Centralise les services et la session locale */
public final class AppConfig {
    // Le même service est partagé par l’authentification et l’historique pour appliquer les bans.
    public static final ReportService SIGNALEMENTS = new MockReportService();
    public static final PlayerService JOUEURS = new MockPlayerService();
    public static final HistoryService HISTORIQUE = new MockHistoryService(SIGNALEMENTS);
    // Le mode API est explicite : aucune bascule silencieuse vers le mock.
    public static final boolean MODE_API = "api".equalsIgnoreCase(System.getenv("SKULL_MODE"));
    public static final ApiClient HTTP = new ApiClient(System.getenv().getOrDefault("SKULL_API_URL", "http://localhost:8080"));
    public static final AuthService AUTHENTIFICATION = MODE_API ? new ApiAuthService(HTTP) : new MockAuthService(SIGNALEMENTS);
    public static final MarketService BOUTIQUE = MODE_API ? new ApiMarketService(HTTP) : new MockMarketService();
    public static final GameService PARTIE = MODE_API ? new ApiGameService(HTTP) : new MockGameService();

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
        if (utilisateurCourant == null) HTTP.autorisation(null);
    }
}
