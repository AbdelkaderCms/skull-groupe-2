package fr.miage.skull.services;
import fr.miage.skull.models.Report;
import java.util.List;
/** Contrat de dépôt et de traitement des signalements et de vérification des bans. */
public interface ReportService {
    void submit(String player, String reason);
    List<Report> pending();
    void reject(long id);
    void ban(long id);
    boolean isBanned(String player);
}
