package Services;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

// Crée et vérifie les jetons JWT (sujet = pseudo ou email admin ; claims = id + role)
@Service
public class JwtService {
    private final SecretKey key; // clé de signature lue dans application.properties
    private final long expirationMs; // durée de validité du token en millisecondes

    // Initialise la clé HMAC et la durée d'expiration depuis la config
    public JwtService(
            @Value("${skull.jwt.secret}") String secret,
            @Value("${skull.jwt.expiration-ms}") long expirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    // Construit un JWT signé contenant l'identité et le rôle
    public String genererToken(Long id, String sujet, String role) {
        Date maintenant = new Date();
        return Jwts.builder()
                .subject(sujet)
                .claim("id", id)
                .claim("role", role)
                .issuedAt(maintenant)
                .expiration(new Date(maintenant.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    // Décode et vérifie la signature du token, puis renvoie ses claims
    public Claims lireClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // true si le token est lisible et non expiré, false sinon
    public boolean estValide(String token) {
        try {
            lireClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}