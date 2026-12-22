package fr.miage.skull.Config;

import fr.miage.skull.Entities.SetEntity;
import fr.miage.skull.repositories.SetRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class DatabaseInitializer {

    private final PasswordEncoder passwordEncoder;
    private final SetRepository setRepository;

    public DatabaseInitializer(PasswordEncoder passwordEncoder, SetRepository setRepository) {
        this.passwordEncoder = passwordEncoder;
        this.setRepository = setRepository;
    }

    @Bean
    CommandLineRunner initDatabase() {

        return args -> {
            if(setRepository.count() == 0) {
                SetEntity setDefaut = new SetEntity();
                setDefaut.setPrix(0);
                this.setRepository.save(setDefaut);
                for (int i = 0; i<5; i++) {
                    SetEntity setPayant = new SetEntity(300);
                    this.setRepository.save(setPayant);
                }
            }
        };
    }
}