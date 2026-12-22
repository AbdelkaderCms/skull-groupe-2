package fr.miage.skull.Entities;

import fr.miage.skull.Models.JoueurPartie;
import jakarta.persistence.*;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name="type")
public class CoupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Integer id;

    @Embedded
    private JoueurPartie joueurEntity;

    public CoupEntity(){}

    public CoupEntity(JoueurPartie joueur){
        this.joueurEntity=joueur;
    }


    public Integer getId(){
        return this.id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public JoueurPartie getJoueurEntity() {
        return joueurEntity;
    }

    public void setJoueurEntity(JoueurPartie joueurEntity) {
        this.joueurEntity = joueurEntity;
    }
}
