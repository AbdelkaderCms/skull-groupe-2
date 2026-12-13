package skull.Services;

import org.springframework.security.core.userdetails.UserDetails;
import skull.Entities.MembreEntity;
import skull.Entities.PartieEntity;
import skull.Models.ScoreData;
import skull.Repositories.MembreRepository;
import skull.Repositories.PartieRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

// Service du Ladder : historique des parties et tableau des scores
@Service
public class LadderService {

    private final PartieRepository partieRepository;
    private final MembreRepository membreRepository;

    public LadderService(PartieRepository partieRepository, MembreRepository membreRepository) {
        this.partieRepository = partieRepository;
        this.membreRepository = membreRepository;
    }

    // Retourne les 5 dernières parties du joueur (liste vide s'il n'en a aucune ou si le pseudo est inconnu)
    public List<PartieEntity> consulterHistorique(UserDetails userDetails) {
        return partieRepository.findTop5ByJoueurs_PseudoOrderByDateDesc(userDetails.getUsername());
    }

    // Retourne les membres classés du plus de points au moins de points, avec leur nombre de victoires
    public List<ScoreData> consulterScores() {
        List<ScoreData> scores = new ArrayList<>();
        for (MembreEntity membre : membreRepository.findAllByOrderByPointsDesc()) {
            long nbVictoires = partieRepository.countByGagnantEntity_Pseudo(membre.getPseudo());
            scores.add(new ScoreData(membre.getPseudo(), membre.getPoints(), nbVictoires));
        }
        return scores;
    }
}