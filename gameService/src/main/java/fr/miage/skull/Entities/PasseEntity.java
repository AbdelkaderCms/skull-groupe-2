package fr.miage.skull.Entities;

import fr.miage.skull.Models.JoueurPartie;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Passe")
public class PasseEntity extends CoupEntity {
    public PasseEntity(){}
    public PasseEntity(JoueurPartie joueur){
        super(joueur);
    }
}
