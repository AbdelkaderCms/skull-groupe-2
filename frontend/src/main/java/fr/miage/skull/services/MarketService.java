package fr.miage.skull.services;

import fr.miage.skull.models.MarketSet;

import java.util.List;

/**
 * Contrat du marketplace, commun aux implémentations locale et distante.
 */
public interface MarketService {
    List<MarketSet> lister(String pseudo) throws Exception;

    // Les implémentations sans routes d’écriture restent en lecture seule.
    default boolean autoriseModifications() {
        return false;
    }

    default void acheter(String pseudo, int id) throws Exception {
        throw new UnsupportedOperationException("Achat indisponible");
    }

    default void equiper(String pseudo, int id) throws Exception {
        throw new UnsupportedOperationException("Équipement indisponible");
    }

    default int solde(String pseudo, int initial) {
        return initial;
    }

    default int equipe(String pseudo) {
        return 1;
    }
}
