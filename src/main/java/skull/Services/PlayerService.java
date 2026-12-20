package skull.Services;

import org.springframework.security.crypto.password.PasswordEncoder;
import skull.DTOs.BannirMembreDTO;
import skull.DTOs.SignalerJoueurDTO;
import skull.Entities.MembreEntity;
import skull.Entities.SetEntity;
import skull.Entities.SignalementEntity;
import skull.Exceptions.ConflictException;
import skull.Exceptions.InvalidPayloadException;
import skull.Exceptions.NotFoundException;
import skull.Repositories.JoueurRepository;
import skull.Repositories.MembreRepository;
import skull.Repositories.SetRepository;
import skull.Repositories.SignalementRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// Service des joueurs : signalements et bannissement
@Service
public class PlayerService {

    private final SignalementRepository signalementRepository;
    private final MembreRepository membreRepository;
    private final PasswordEncoder passwordEncoder;
    private final JoueurRepository joueurRepository;
    private final SetRepository setRepository;

    public PlayerService(SignalementRepository signalementRepository, MembreRepository membreRepository, PasswordEncoder passwordEncoder, JoueurRepository joueurRepository, SetRepository setRepository) {
        this.signalementRepository = signalementRepository;
        this.membreRepository = membreRepository;
        this.passwordEncoder = passwordEncoder;
        this.joueurRepository = joueurRepository;
        this.setRepository = setRepository;
    }

    public void inscription(MembreEntity membre) throws ConflictException {
        if (joueurRepository.existsByPseudo(membre.getPseudo())){
            throw new ConflictException("Pseudo déjà utilisé");
        }
        if (membreRepository.existsByEmail(membre.getEmail())){
            throw new ConflictException("Email déjà utilisé");
        }
        SetEntity set = this.setRepository.getByPrix(0);
        membre.addSetPossedes(set);
        membre.setSetEntity(set);
        membre.setMdp(passwordEncoder.encode(membre.getMdp()));

        membreRepository.save(membre);
    }

    public MembreEntity consulterJoueur(String pseudo) throws NotFoundException{
        return membreRepository.findByPseudo(pseudo).orElseThrow(() -> new NotFoundException("Le membre n'existe pas"));
    }

    // Enregistre un signalement : 400 si les champs sont invalides, 404 si le joueur signalé n'existe pas
    public SignalementEntity signalerJoueur(SignalerJoueurDTO dto) {
        if (dto == null || dto.getIdJoueurSignale() == null
                || dto.getMotif() == null || dto.getMotif().isBlank()) {
            throw new InvalidPayloadException("Champs invalides");
        }
        MembreEntity membre = membreRepository.findById(dto.getIdJoueurSignale())
                .orElseThrow(() -> new NotFoundException("Joueur signalé introuvable"));
        SignalementEntity signalement = new SignalementEntity();
        signalement.setMotif(dto.getMotif());
        signalement.setDescription(dto.getDescription());
        signalement.setMembreEntity(membre);
        return signalementRepository.save(signalement);
    }

    // Retourne tous les signalements enregistrés (pour l'administrateur)
    public List<SignalementEntity> consulterSignalements() {
        return signalementRepository.findAll();
    }

    // Bannit un membre : 400 si la demande est invalide, 404 si le membre n'existe pas
    public void bannirMembre(Long id, BannirMembreDTO dto) {
        if (dto == null || !Boolean.TRUE.equals(dto.getEstBanni())) {
            throw new InvalidPayloadException("Requete invalide");
        }
        MembreEntity membre = membreRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Membre inexistant"));
        membre.setEstBanni(true);
        membreRepository.save(membre);

        signalementRepository.findAll()
                .stream()
                .filter(s -> s.getMembreEntity().getId().equals(id))
                .forEach(signalementRepository::delete);
    }

    public void rejeterSignalement(Integer id) {
        SignalementEntity signalement = signalementRepository.findById(id).orElseThrow(
                () -> new NotFoundException("Signalement inexistant")
        );
        signalementRepository.delete(signalement);
    }
}