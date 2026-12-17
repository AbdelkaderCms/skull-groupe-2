package skull.Entities;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

@Entity
public class MembreEntity extends JoueurEntity{
    private String email;
    private String mdp;
    private Integer points;
    private Integer monnaie;
    private Boolean estBanni;
    private String role;

    @ManyToOne
    private SetEntity setCourant;

    @ManyToMany
    @JoinTable(
            name="membre_sets",
            joinColumns =@JoinColumn(name="membre_entity_id"),
            inverseJoinColumns=@JoinColumn(name = "set_entity_id")
    )
    private Set<SetEntity> sets;

    public MembreEntity(){
        this.estBanni = false;
        this.sets = new HashSet<>();;
    }

    public String getEmail() {
        return email;
    }

    public String getMdp() {
        return mdp;
    }

    public Integer getPoints() {
        return points;
    }

    public Integer getMonnaie() {
        return monnaie;
    }

    public Boolean getEstBanni() {
        return estBanni;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setMdp(String mdp) {
        this.mdp = mdp;
    }

    public void setRole(String role) { this.role = role; }

    public String getRole() { return this.role; }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public void setMonnaie(Integer monnaie) {
        this.monnaie = monnaie;
    }

    public void setEstBanni(Boolean estBanni) {
        this.estBanni = estBanni;
    }

    public void setSetCourant(SetEntity set){
            this.setCourant=set;
    }
    public SetEntity getSetCourant(){
        return this.setCourant;
    }

    public void addSetPossedes(SetEntity set){
        this.sets.add(set);
    }
    public Set<SetEntity> getSetsPossedes(){
        return this.sets;
    }

}
