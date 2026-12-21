package fr.miage.skull.Model;

public class AuthResponseData {

    private String token;

    public AuthResponseData(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }
}
