package skull.Entities;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Passe")
public class PasseEntity extends CoupEntity {
    public PasseEntity(){}
    public PasseEntity(JoueurEntity joueur){
        super(joueur);
    }
}
