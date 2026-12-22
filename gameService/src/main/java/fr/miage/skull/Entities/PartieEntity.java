package fr.miage.skull.Entities;

import fr.miage.skull.Models.JoueurPartie;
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
    private LocalDateTime date;
    private Integer pointGagne;
    private Integer monnaieGagne;
    private List<String> joueursIA;

    @ElementCollection
    @OrderColumn(name = "position_joueur")
    private List<JoueurPartie> joueurs;

    private String joueurCourant;

    private String gagnantEntity;

    @OrderBy("id ASC")
    @OneToMany
    @JoinColumn(name="partie_id", referencedColumnName = "id")
    private List<MancheEntity> mancheEntities;

    @OneToMany
    @JoinColumn(name="partie_id", referencedColumnName = "id")
    private List<EvenementEntity> evenementEntities;

    public PartieEntity(){}
    public PartieEntity(Integer nbJoueurs){
        this.nbJoueurs=nbJoueurs;
        this.date= LocalDateTime.now();
        this.joueurs=new ArrayList<>();
        this.joueursIA=new ArrayList<>();
        this.evenementEntities=new ArrayList<>();
        this.mancheEntities = new ArrayList<>();
    }

    public Long getId(){
        return this.id;
    }

    public Integer getNbJoueurs() {
        return nbJoueurs;
    }

    public String getGagnant() {
        return gagnantEntity;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public List<EvenementEntity> getEvenementEntities() {
        return evenementEntities;
    }

    public List<JoueurPartie> getJoueurs() {
        return joueurs;
    }

    public List<String> getJoueursIA() {
        return joueursIA;
    }

    public List<MancheEntity> getMancheEntities() {
        return mancheEntities;
    }

    public String getJoueurCourant() {
        return joueurCourant;
    }

    public void setJoueurCourant(String joueurCourant) {
        this.joueurCourant = joueurCourant;
    }

    public void ajoutJoueur(JoueurPartie joueur){
        this.joueurs.add(joueur);
    }

    public void ajoutManche(MancheEntity manche) {
        this.mancheEntities.add(manche);
    }

    public void ajoutJoueurIA(String joueurIA) {
        this.joueursIA.add(joueurIA);
    }

    public void setGagnantEntity(String gagnantEntity) {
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

    public String getGagnantEntity() {
        return gagnantEntity;
    }
}
