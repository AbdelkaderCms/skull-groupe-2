package fr.miage.skull.DTOs;

public class NotificationDTO<T> {
    private TypeAction type;
    private T donnees;

    public NotificationDTO(TypeAction type, T donnes){
        this.type = type; //Type de l'action
        this.donnees = donnes; //données liées à l'action
    }

    public TypeAction getType() {
        return type;
    }

    public T getDonnees() {
        return donnees;
    }
}
