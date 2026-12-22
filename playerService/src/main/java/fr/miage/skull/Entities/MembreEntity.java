package fr.miage.skull.Entities;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

@Entity
public class MembreEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String pseudo;
    private String email;
    private String mdp;
    private Integer points;
    private Integer monnaie;
    private Boolean estBanni;
    private String role;
    private Integer set;
    private Set<Integer> sets;

    public MembreEntity(){
        this.estBanni = false;
        this.sets = new HashSet<>();;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getPseudo() {
        return pseudo;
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

    public void addSetPossedes(Integer set){
        this.sets.add(set);
    }
    public Set<Integer> getSetsPossedes(){
        return this.sets;
    }

    public void setPseudo(String pseudo) {
        this.pseudo = pseudo;
    }

    public Integer getSet() {
        return set;
    }

    public void setSet(Integer set) {
        this.set = set;
    }
}
