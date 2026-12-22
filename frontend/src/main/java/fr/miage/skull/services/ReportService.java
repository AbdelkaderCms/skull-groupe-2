package fr.miage.skull.services;

import fr.miage.skull.models.Report;

import java.util.List;

/** Contrat commun pour la consultation et le traitement administratif des signalements. */
public interface ReportService {
    List<Report> enAttente() throws Exception;

    boolean peutRejeter(Report signalement);

    boolean peutBannir(Report signalement);

    void rejeter(Report signalement) throws Exception;

    void bannir(Report signalement) throws Exception;
}
