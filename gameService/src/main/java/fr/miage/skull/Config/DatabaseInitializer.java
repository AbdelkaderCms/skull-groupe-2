package fr.miage.skull.Config;

import fr.miage.skull.Entities.TuileEntity;
import fr.miage.skull.Entities.TypeTuile;
import fr.miage.skull.repositories.TuileRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class DatabaseInitializer {

    private final PasswordEncoder passwordEncoder;
    private final TuileRepository tuileRepository;

    public DatabaseInitializer(PasswordEncoder passwordEncoder, TuileRepository tuileRepository) {
        this.passwordEncoder = passwordEncoder;
        this.tuileRepository = tuileRepository;
    }

    @Bean
    CommandLineRunner initDatabase() {

        return args -> {
            if (this.tuileRepository.count() == 0) {
                TuileEntity tuile0 = new TuileEntity();
                tuile0.setId(0);
                tuile0.setType(TypeTuile.CRANE);
                TuileEntity tuile1 = new TuileEntity();
                tuile1.setId(1);
                tuile1.setType(TypeTuile.FLEUR);
                TuileEntity tuile2 = new TuileEntity();
                tuile2.setId(2);
                tuile2.setType(TypeTuile.FLEUR);
                TuileEntity tuile3 = new TuileEntity();
                tuile3.setId(3);
                tuile3.setType(TypeTuile.FLEUR);
                Set<TuileEntity> tuiles = new HashSet<>();
                tuiles.add(tuile0);
                tuiles.add(tuile1);
                tuiles.add(tuile2);
                tuiles.add(tuile3);
                this.tuileRepository.saveAll(tuiles);
            }
        };
    }
}