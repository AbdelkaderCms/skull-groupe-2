package Entities;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
@DiscriminatorValue("PoseTuile")
public class PoseTuileEntity extends CoupEntity{
    @ManyToOne
    private TuileEntity tuileEntity;

    public PoseTuileEntity(){}
    public PoseTuileEntity(JoueurEntity joueur, TuileEntity tuile){
        super(joueur);
        this.tuileEntity=tuile;
    }

    @Override
    public JoueurEntity getJoueurEntity() {
        return super.getJoueurEntity();
    }

    @Override
    public void setJoueurEntity(JoueurEntity joueurEntity) {
        super.setJoueurEntity(joueurEntity);
    }

    public TuileEntity getTuileEntity() {
        return tuileEntity;
    }

    public void setTuileEntity(TuileEntity tuileEntity) {
        this.tuileEntity = tuileEntity;
    }
}
