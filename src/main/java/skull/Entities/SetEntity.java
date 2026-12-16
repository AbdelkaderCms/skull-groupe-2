package skull.Entities;

import jakarta.persistence.*;

import java.util.Set;

@Entity
public class SetEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private Integer prix;

    @ManyToMany
    @JoinTable(name="set_tuiles",
            joinColumns= @JoinColumn(name="set_entity_id"),
            inverseJoinColumns = @JoinColumn(name="tuile_entity_id"))
    private Set<TuileEntity> tuileEntities;

    public SetEntity(){}
    public SetEntity(Integer prix){
        this.prix=prix;
    }
    public Integer getPrix() {
        return prix;
    }

    public void setPrix(Integer prix) {
        this.prix = prix;
    }

    public Integer getId() {
        return id;
    }

    public void setTuileEntities(Set<TuileEntity> tuileEntities) {
        this.tuileEntities = tuileEntities;
    }

    public Set<TuileEntity> getTuileEntities() {
        return tuileEntities;
    }
}
