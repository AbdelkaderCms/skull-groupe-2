package Services;

import DTOs.ConnexionDTO;
import DTOs.ConnexionResponseDTO;
import DTOs.InscriptionDTO;
import Entities.AdminEntity;
import Entities.MembreEntity;
import Exceptions.ConflictException;
import Exceptions.ForbiddenException;
import Exceptions.InvalidPayloadException;
import Exceptions.UnauthorizedException;
import Repositories.AdminRepository;
import Repositories.MembreRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.regex.Pattern;

// Service d'authentification : inscription, connexion et création du compte administrateur
@Service
public class AuthService {
    // Mot de passe : au moins 8 caractères, une majuscule et un caractère spécial
    private static final Pattern FORMAT_MDP = Pattern.compile("^(?=.*[A-Z])(?=.*[^A-Za-z0-9]).{8,}$");
    // Email : texte@domaine.extension, sans espace
    private static final Pattern FORMAT_MAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    // Même message pour un email inconnu et un mauvais mot de passe, pour ne pas révéler quels emails sont inscrits
    private static final String IDENTIFIANTS_INCORRECTS = "Email ou mot de passe incorrects";

    private final MembreRepository membreRepository;
    private final AdminRepository adminRepository;
    // BCrypt : hachage à sens unique avec sel aléatoire, le mot de passe n'est jamais stocké en clair
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwtService; // génère le jeton JWT à la connexion

    public AuthService(MembreRepository membreRepository, AdminRepository adminRepository, JwtService jwtService) {
        this.membreRepository = membreRepository;
        this.adminRepository = adminRepository;
        this.jwtService = jwtService;
    }

    // Inscrit un nouveau membre : 400 si un champ manque ou a un mauvais format, 409 si le pseudo ou l'email est déjà pris
    @Transactional
    public MembreEntity inscrire(InscriptionDTO dto) throws InvalidPayloadException, ConflictException {
        if (dto == null || estVide(dto.getPseudo()) || estVide(dto.getMail()) || estVide(dto.getMdp())) {
            throw new InvalidPayloadException("Champ requis manquant");
        }
        String pseudo = dto.getPseudo().trim();
        String mail = normaliser(dto.getMail());
        if (FORMAT_MAIL.matcher(mail).matches() == false) {
            throw new InvalidPayloadException("Format d'email invalide");
        }
        if (FORMAT_MDP.matcher(dto.getMdp()).matches() == false) {
            throw new InvalidPayloadException("Le mot de passe doit contenir au moins 8 caractères, une majuscule et un caractère spécial");
        }
        if (membreRepository.existsByPseudo(pseudo)) {
            throw new ConflictException("Pseudo déjà utilisé");
        }
        // L'email ne doit appartenir ni à un membre ni à l'administrateur
        if (membreRepository.existsByEmail(mail) || adminRepository.existsById(mail)) {
            throw new ConflictException("Email déjà utilisé");
        }

        // Nouveau membre : mot de passe haché, 0 point, 0 pièce, non banni
        MembreEntity membre = new MembreEntity();
        membre.setPseudo(pseudo);
        membre.setEmail(mail);
        membre.setMdp(encoder.encode(dto.getMdp()));
        membre.setPoints(0);
        membre.setMonnaie(0);
        membre.setEstBanni(false);
        return membreRepository.save(membre);
    }

    // Connecte un administrateur ou un membre : 400 si un champ manque, 401 si les identifiants sont faux, 403 si le membre est banni
    public ConnexionResponseDTO connecter(ConnexionDTO dto) throws InvalidPayloadException, UnauthorizedException, ForbiddenException {
        if (dto == null || estVide(dto.getMail()) || estVide(dto.getMdp())) {
            throw new InvalidPayloadException("Champ requis manquant");
        }
        String mail = normaliser(dto.getMail());

        // L'administrateur se connecte par la même route, avec le rôle ADMIN
        Optional<AdminEntity> admin = adminRepository.findById(mail);
        if (admin.isPresent()) {
            // matches() compare le mot de passe saisi au hash enregistré
            if (encoder.matches(dto.getMdp(), admin.get().getMdp()) == false) {
                throw new UnauthorizedException(IDENTIFIANTS_INCORRECTS);
            }
            // Génère un JWT pour l'administrateur
            String tokenAdmin = jwtService.genererToken(null, admin.get().getEmail(), "ADMIN");
            return new ConnexionResponseDTO(null, admin.get().getEmail(), "ADMIN", tokenAdmin);
        }

        MembreEntity membre = membreRepository.findByEmail(mail)
                .orElseThrow(() -> new UnauthorizedException(IDENTIFIANTS_INCORRECTS));
        if (encoder.matches(dto.getMdp(), membre.getMdp()) == false) {
            throw new UnauthorizedException(IDENTIFIANTS_INCORRECTS);
        }
        // Vérifié après le mot de passe : seul le vrai propriétaire du compte apprend qu'il est banni
        if (Boolean.TRUE.equals(membre.getEstBanni())) {
            throw new ForbiddenException("Compte banni");
        }
        // Génère un JWT pour le membre connecté
        String tokenMembre = jwtService.genererToken(membre.getId(), membre.getPseudo(), "MEMBRE");
        return new ConnexionResponseDTO(membre.getId(), membre.getPseudo(), "MEMBRE", tokenMembre);
    }

    // Crée le compte administrateur au premier démarrage (appelée par AdminInitializer) ; ne fait rien s'il existe déjà
    @Transactional
    public void creerAdminSiAbsent(String email, String mdp) {
        String mail = normaliser(email);
        if (adminRepository.existsById(mail)) {
            return;
        }
        AdminEntity admin = new AdminEntity();
        admin.setEmail(mail);
        admin.setMdp(encoder.encode(mdp));
        adminRepository.save(admin);
    }

    // Vrai si la valeur est absente ou ne contient que des espaces
    private boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }

    // Supprime les espaces et met en minuscules, pour que Jean@Mail.fr et jean@mail.fr soient le même compte
    private String normaliser(String mail) {
        return mail.trim().toLowerCase();
    }
}