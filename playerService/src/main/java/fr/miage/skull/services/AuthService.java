package fr.miage.skull.services;

import fr.miage.skull.Model.AuthRequestData;
import fr.miage.skull.Model.AuthResponseData;
import fr.miage.skull.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    public AuthResponseData connecter(AuthRequestData request) {

        // 1. Authentification
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getPseudo(),
                        request.getMdp()
                )
        );

        // 2. Récupération directe du UserDetails validé
        UserDetails user = (UserDetails) auth.getPrincipal();

        // 3. Génération du token
        String jwtToken = jwtService.generateToken(user);

        return new AuthResponseData(jwtToken);
    }
}