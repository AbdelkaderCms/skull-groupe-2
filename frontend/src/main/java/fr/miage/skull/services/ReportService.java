package fr.miage.skull.services;

import fr.miage.skull.models.Report;

import java.util.List;

/**
 * Contrat de dépôt et de traitement des signalements et de vérification des bans.
 */
public interface ReportService {
    void soumettre(String joueur, String motif);

    List<Report> enAttente();

    void rejeter(long id);

    void bannir(long id);

    boolean estBanni(String joueur);
}
