package skull.Entities;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
public class MancheEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private Boolean estEnCours;
    private Boolean estGagnee;

    @ManyToOne
    private JoueurEntity joueurEntity;

    @ManyToOne
    private TuileEntity tuileEntity;

    @OrderBy("id ASC")
    @OneToMany
    @JoinColumn(name="manche_id", referencedColumnName = "id")
    private List<CoupEntity> coupEntities;

    public MancheEntity(){
        this.estEnCours=true;
        this.coupEntities = new ArrayList<>();
    }

    public Integer getId() {
        return id;
    }

    public Boolean getEstEnCours() {
        return estEnCours;
    }

    public Boolean getEstGagnee() {
        return estGagnee;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public void setEstEnCours(Boolean estEnCours) {
        this.estEnCours = estEnCours;
    }

    public void setEstGagnee(Boolean estGagnee) {
        this.estGagnee = estGagnee;
    }

    public JoueurEntity getJoueurEntity() {
        return joueurEntity;
    }

    public void setJoueurEntity(JoueurEntity joueurEntity) {
        this.joueurEntity = joueurEntity;
    }

    public List<CoupEntity> getCoupEntities() {
        return coupEntities;
    }

    public void addCoupEntities(CoupEntity coupEntity) {
        this.coupEntities.add(coupEntity);
    }

    public TuileEntity getTuileEntity() {
        return tuileEntity;
    }

    public void setTuileEntity(TuileEntity tuileEntity) {
        this.tuileEntity = tuileEntity;
    }
}
