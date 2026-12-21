package fr.miage.skull.security;

import fr.miage.skull.repositories.MembreRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    private final MembreRepository membreRepository;

    public CustomUserDetailsService(
            MembreRepository membreRepository) {
        this.membreRepository = membreRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String pseudo) throws UsernameNotFoundException {

        return membreRepository
                .findByPseudo(pseudo)
                .map(user -> new User(
                        user.getPseudo(),
                        user.getMdp(),
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
                ) )
                .orElseThrow(() ->
                        new UsernameNotFoundException("Utilisateur introuvable")
                );

    }
}