package fr.miage.skull.Entities;

import fr.miage.skull.Models.JoueurPartie;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

@Entity
@DiscriminatorValue("PoseTuile")
public class PoseTuileEntity extends CoupEntity{
    @ManyToOne
    private TuileEntity tuileEntity;

    public PoseTuileEntity(){}
    public PoseTuileEntity(JoueurPartie joueur, TuileEntity tuile){
        super(joueur);
        this.tuileEntity=tuile;
    }

    @Override
    public JoueurPartie getJoueurEntity() {
        return super.getJoueurEntity();
    }

    @Override
    public void setJoueurEntity(JoueurPartie joueurEntity) {
        super.setJoueurEntity(joueurEntity);
    }

    public TuileEntity getTuileEntity() {
        return tuileEntity;
    }

    public void setTuileEntity(TuileEntity tuileEntity) {
        this.tuileEntity = tuileEntity;
    }
}
