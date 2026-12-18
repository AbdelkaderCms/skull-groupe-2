package skull.Models;

public class JoueurData {
    private Long id;
    private String pseudo;
    private Boolean estMembre;


    public JoueurData(String pseudo, Boolean estMembre, Long id){
        this.id = id;
        this.pseudo = pseudo;
        this.estMembre = estMembre;
    }

    public Long getId() {
        return id;
    }

    public String getPseudo() {
        return pseudo;
    }

    public Boolean getEstMembre() {
        return estMembre;
    }
}
