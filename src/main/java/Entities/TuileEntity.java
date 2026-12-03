package Entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class TuileEntity {
    @Id
    private Integer id;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

}
