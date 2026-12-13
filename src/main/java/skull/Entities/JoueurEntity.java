package skull.Entities;

import jakarta.persistence.*;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public class JoueurEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String pseudo;

    @ManyToOne
    private SetEntity setEntity;

    public Long getId() {
        return id;
    }

    public String getPseudo() {
        return pseudo;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setPseudo(String pseudo) {
        this.pseudo = pseudo;
    }

    public SetEntity getSetEntity() {
        return setEntity;
    }

    public void setSetEntity(SetEntity setEntity) {
        this.setEntity = setEntity;
    }
}
