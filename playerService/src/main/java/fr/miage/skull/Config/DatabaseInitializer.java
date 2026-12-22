package fr.miage.skull.Config;

import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.repositories.MembreRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class DatabaseInitializer {

    private final MembreRepository membreRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseInitializer(MembreRepository membreRepository, PasswordEncoder passwordEncoder) {
        this.membreRepository = membreRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Bean
    CommandLineRunner initDatabase() {

        return args -> {
            if (this.membreRepository.count() == 0) {

                MembreEntity admin = new MembreEntity();
                admin.setPseudo("admin");
                admin.setMdp(this.passwordEncoder.encode("admin"));
                admin.setEmail("test@test.com");
                admin.setRole("ADMIN");
                admin.setPoints(0);
                admin.setMonnaie(0);
                admin.setEstBanni(false);

                this.membreRepository.save(admin);
            }
        };
    }
}