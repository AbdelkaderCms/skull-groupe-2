package fr.miage.skull.Entities;

import fr.miage.skull.Models.JoueurPartie;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

@Entity
@DiscriminatorValue("Revelation")
public class RevelationEntity extends CoupEntity{
    @ManyToOne
    private TuileEntity tuileEntity;

    private String joueurEntityReveler;

    public RevelationEntity(){
    }

    public RevelationEntity(JoueurPartie joueur, TuileEntity tuile, String joueurReveler){
        this.setJoueurEntity(joueur);
        this.tuileEntity=tuile;
        this.joueurEntityReveler=joueurReveler;
    }

    public TuileEntity getTuileEntity() {
        return tuileEntity;
    }

    public void setTuileEntity(TuileEntity tuileEntity) {
        this.tuileEntity = tuileEntity;
    }

    public String getJoueurEntityReveler() {
        return joueurEntityReveler;
    }

    public void setJoueurEntityReveler(String joueurEntity) {
        this.joueurEntityReveler = joueurEntity;
    }
}
