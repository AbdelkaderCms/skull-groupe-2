package fr.miage.skull.Entities;

import jakarta.persistence.*;

@Entity
public class TuileEntity {
    @Id
    private Integer id;
    @Enumerated(EnumType.STRING)
    private TypeTuile type;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public TypeTuile getType() {
        return type;
    }

    public void setType(TypeTuile type) {
        this.type = type;
    }
}
