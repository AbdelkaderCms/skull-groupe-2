package skull.Models;

public class AuthResponseData {

    private String token;

    public AuthResponseData(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }
}
