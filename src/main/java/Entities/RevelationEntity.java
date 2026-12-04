package Entities;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

@Entity
@DiscriminatorValue("Revelation")
public class RevelationEntity extends CoupEntity{
    @ManyToOne
    private TuileEntity tuileEntity;

    @ManyToOne
    private JoueurEntity joueurEntity;

    public RevelationEntity(){
    }

    public RevelationEntity(MembreEntity membre, TuileEntity tuile, JoueurEntity joueur){
        this.setMembreEntity(membre);
        this.tuileEntity=tuile;
        this.joueurEntity=joueur;
    }

    public TuileEntity getTuileEntity() {
        return tuileEntity;
    }

    public void setTuileEntity(TuileEntity tuileEntity) {
        this.tuileEntity = tuileEntity;
    }

    public JoueurEntity getJoueurEntity() {
        return joueurEntity;
    }

    public void setJoueurEntity(JoueurEntity joueurEntity) {
        this.joueurEntity = joueurEntity;
    }
}
