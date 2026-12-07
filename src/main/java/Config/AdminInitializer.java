package Config;

import Services.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Crée le compte administrateur au premier démarrage de l'application (exigence du sujet)
@Component
public class AdminInitializer implements CommandLineRunner {
    private final AuthService authService;
    private final String email;
    private final String mdp;

    // Identifiants de l'admin lus dans application.properties (skull.admin.email et skull.admin.mdp)
    public AdminInitializer(AuthService authService,
                            @Value("${skull.admin.email}") String email,
                            @Value("${skull.admin.mdp}") String mdp) {
        this.authService = authService;
        this.email = email;
        this.mdp = mdp;
    }

    // Appelée une seule fois par Spring après le démarrage ; ne crée rien si l'admin existe déjà
    @Override
    public void run(String... args) {
        authService.creerAdminSiAbsent(email, mdp);
    }
}