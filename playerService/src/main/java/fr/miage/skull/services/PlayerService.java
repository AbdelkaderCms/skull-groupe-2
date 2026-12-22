package fr.miage.skull.services;

import fr.miage.skull.DTOs.AjoutSetDTO;
import fr.miage.skull.DTOs.BannirMembreDTO;
import fr.miage.skull.DTOs.SignalerJoueurDTO;
import fr.miage.skull.DTOs.UpdateScoreDTO;
import fr.miage.skull.Entities.MembreEntity;
import fr.miage.skull.Entities.SignalementEntity;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.InvalidPayloadException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.repositories.MembreRepository;
import fr.miage.skull.repositories.SignalementRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// Service des joueurs : signalements et bannissement
@Service
public class PlayerService {

    private final SignalementRepository signalementRepository;
    private final MembreRepository membreRepository;
    private final PasswordEncoder passwordEncoder;

    public PlayerService(SignalementRepository signalementRepository, MembreRepository membreRepository, PasswordEncoder passwordEncoder) {
        this.signalementRepository = signalementRepository;
        this.membreRepository = membreRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void inscription(MembreEntity membre) throws ConflictException {
        if (membreRepository.existsByPseudo(membre.getPseudo())){
            throw new ConflictException("Pseudo déjà utilisé");
        }
        if (membreRepository.existsByEmail(membre.getEmail())){
            throw new ConflictException("Email déjà utilisé");
        }
        Integer set = 1;
        membre.addSetPossedes(set);
        membre.setSet(set);
        membre.setMdp(passwordEncoder.encode(membre.getMdp()));

        membreRepository.save(membre);
    }

    public MembreEntity consulterJoueur(String pseudo) throws NotFoundException {
        return membreRepository.findByPseudo(pseudo).orElseThrow(() -> new NotFoundException("Le membre n'existe pas"));
    }

    // Enregistre un signalement : 400 si les champs sont invalides, 404 si le joueur signalé n'existe pas
    public SignalementEntity signalerJoueur(SignalerJoueurDTO dto) {
        if (dto == null || dto.getPseudoJoueurSignale() == null
                || dto.getMotif() == null || dto.getMotif().isBlank()) {
            throw new InvalidPayloadException("Champs invalides");
        }
        MembreEntity membre = membreRepository.findByPseudo(dto.getPseudoJoueurSignale())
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

    @Transactional
    public void updateScore(String pseudo, UpdateScoreDTO update) throws NotFoundException{
        MembreEntity membre = membreRepository.findByPseudo(pseudo)
                .orElseThrow(() -> new NotFoundException("joueur introuvable"));
        membre.setMonnaie(membre.getMonnaie() + update.getMonnaie());
        membre.setPoints(membre.getPoints() + update.getScore());
        membreRepository.save(membre);
    }

    @Transactional
    public void ajoutSet(String pseudo, AjoutSetDTO update) throws NotFoundException{
        MembreEntity membre = membreRepository.findByPseudo(pseudo)
                .orElseThrow(() -> new NotFoundException("joueur introuvable"));
        membre.setMonnaie(membre.getMonnaie() - update.getPrix());
        membre.addSetPossedes(update.getSetId());
        membreRepository.save(membre);
    }

    @Transactional
    public void setSetCourant(String pseudo, Integer idSet) throws NotFoundException{
        MembreEntity membre = membreRepository.findByPseudo(pseudo)
                .orElseThrow(() -> new NotFoundException("joueur introuvable"));
        membre.setSet(idSet);
        membreRepository.save(membre);
    }

    public List<MembreEntity> getMembresByPoints() {
        return membreRepository.findAllByOrderByPointsDesc();
    }
}