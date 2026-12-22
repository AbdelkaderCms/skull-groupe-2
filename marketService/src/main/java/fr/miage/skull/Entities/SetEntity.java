package fr.miage.skull.Entities;

import jakarta.persistence.*;

@Entity
public class SetEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private Integer prix;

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

}
