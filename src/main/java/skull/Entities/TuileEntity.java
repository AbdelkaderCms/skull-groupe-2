package skull.Entities;

import jakarta.persistence.*;

@Entity
public class TuileEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private Boolean estCache;
    @Enumerated(EnumType.STRING)
    private TypeTuile type;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Boolean getEstCache() {
        return estCache;
    }

    public void setEstCache(Boolean estCache) {
        this.estCache = estCache;
    }

    public TypeTuile getType() {
        return type;
    }

    public void setType(TypeTuile type) {
        this.type = type;
    }
}
