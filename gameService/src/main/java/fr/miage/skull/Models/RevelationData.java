package fr.miage.skull.Models;

import fr.miage.skull.Entities.RevelationEntity;

public class RevelationData {
    private RevelationEntity revelation;
    private int objectif;
    private int fleursRevelees;
    private String statut;

    public RevelationData(RevelationEntity revelation, int objectif, int fleursRevelees, String statut){
        this.revelation = revelation;
        this.objectif = objectif;
        this.fleursRevelees = fleursRevelees;
        this.statut = statut;
    }

    public RevelationEntity getRevelation() {
        return revelation;
    }

    public int getObjectif() {
        return objectif;
    }

    public int getFleursRevelees() {
        return fleursRevelees;
    }

    public String getStatut() {
        return statut;
    }
}
