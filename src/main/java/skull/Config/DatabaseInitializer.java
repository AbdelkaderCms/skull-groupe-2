package skull.Config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import skull.Entities.MembreEntity;
import skull.Entities.SetEntity;
import skull.Entities.TuileEntity;
import skull.Entities.TypeTuile;
import skull.Repositories.MembreRepository;
import skull.Repositories.SetRepository;
import skull.Repositories.TuileRepository;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class DatabaseInitializer {

    private final MembreRepository membreRepository;
    private final PasswordEncoder passwordEncoder;
    private final TuileRepository tuileRepository;
    private final SetRepository setRepository;

    public DatabaseInitializer(MembreRepository membreRepository, PasswordEncoder passwordEncoder, TuileRepository tuileRepository, SetRepository setRepository) {
        this.membreRepository = membreRepository;
        this.passwordEncoder = passwordEncoder;
        this.tuileRepository = tuileRepository;
        this.setRepository = setRepository;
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
                SetEntity setDefaut = new SetEntity();
                setDefaut.setPrix(0);
                setDefaut.setTuileEntities(tuiles);
                this.setRepository.save(setDefaut);
                SetEntity setPayant = new SetEntity(300);
                setPayant.setTuileEntities(tuiles);
                this.setRepository.save(setPayant);
            }
        };
    }
}