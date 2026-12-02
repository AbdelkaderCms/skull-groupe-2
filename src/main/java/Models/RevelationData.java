package Models;

import Entities.PoseTuileEntity;

public class RevelationData {
    private PoseTuileEntity pose;
    private int objectif;
    private int fleursRevelees;
    private String statut;

    public RevelationData(PoseTuileEntity pose, int objectif, int fleursRevelees, String statut){
        this.pose = pose;
        this.objectif = objectif;
        this.fleursRevelees = fleursRevelees;
        this.statut = statut;
    }

    public PoseTuileEntity getPose() {
        return pose;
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
