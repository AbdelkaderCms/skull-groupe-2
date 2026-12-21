package skull.Entities;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

@Entity
@DiscriminatorValue("Revelation")
public class RevelationEntity extends CoupEntity{
    @ManyToOne
    private TuileEntity tuileEntity;

    @ManyToOne
    private JoueurEntity joueurEntityReveler;

    public RevelationEntity(){
    }

    public RevelationEntity(JoueurEntity joueur, TuileEntity tuile, JoueurEntity joueurReveler){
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

    public JoueurEntity getJoueurEntityReveler() {
        return joueurEntityReveler;
    }

    public void setJoueurEntityReveler(JoueurEntity joueurEntity) {
        this.joueurEntityReveler = joueurEntity;
    }
}
