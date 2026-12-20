package skull.Entities;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class PartieEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Integer nbJoueurs;
    private Integer nbIA;
    private LocalDateTime date;
    private Integer pointGagne;
    private Integer monnaieGagne;

    @ManyToOne
    private JoueurEntity joueurCourant;

    @ManyToOne
    //Gagnant
    private JoueurEntity gagnantEntity;

    @OrderBy("id ASC")
    @OneToMany
    @JoinColumn(name="partie_id", referencedColumnName = "id")
    private List<MancheEntity> mancheEntities;

    @OneToMany
    @JoinColumn(name="partie_id", referencedColumnName = "id")
    private List<EvenementEntity> evenementEntities;

    @ManyToMany
    @JoinTable(
            name="parties_joueurs",
            joinColumns =@JoinColumn(name="partie_entity_id"),
            inverseJoinColumns=@JoinColumn(name = "joueur_entity_id")
    )
    private List<JoueurEntity> joueurs;

    public PartieEntity(){}
    public PartieEntity(Integer nbJoueurs,Integer nbIA){
        this.nbJoueurs=nbJoueurs;
        this.nbIA=nbIA;
        this.date= LocalDateTime.now();
        this.joueurs=new ArrayList<>();
        this.evenementEntities=new ArrayList<>();
        this.mancheEntities = new ArrayList<>();
    }

    public Long getId(){
        return this.id;
    }

    public Integer getNbIA() {
        return nbIA;
    }

    public Integer getNbJoueurs() {
        return nbJoueurs;
    }

    public JoueurEntity getGagnant() {
        return gagnantEntity;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public List<EvenementEntity> getEvenementEntities() {
        return evenementEntities;
    }

    public List<JoueurEntity> getJoueurs() {
        return joueurs;
    }

    public List<MancheEntity> getMancheEntities() {
        return mancheEntities;
    }

    public JoueurEntity getJoueurCourant() {
        return joueurCourant;
    }

    public void setJoueurCourant(JoueurEntity joueurCourant) {
        this.joueurCourant = joueurCourant;
    }

    public void ajoutJoueur(JoueurEntity joueur){
        this.joueurs.add(joueur);
    }

    public void ajoutManche(MancheEntity manche) {
        this.mancheEntities.add(manche);
    }

    public void setGagnantEntity(JoueurEntity gagnantEntity) {
        this.gagnantEntity = gagnantEntity;
    }

    public void ajoutEvenementEntity(EvenementEntity evenementEntity){
        this.evenementEntities.add(evenementEntity);
    }

    public void setMonnaieGagne(Integer monnaieGagne) {
        this.monnaieGagne = monnaieGagne;
    }

    public void setPointGagne(Integer pointGagne) {
        this.pointGagne = pointGagne;
    }

    public Integer getPointGagne() {
        return pointGagne;
    }

    public Integer getMonnaieGagne() {
        return monnaieGagne;
    }

    public JoueurEntity getGagnantEntity() {
        return gagnantEntity;
    }
}
