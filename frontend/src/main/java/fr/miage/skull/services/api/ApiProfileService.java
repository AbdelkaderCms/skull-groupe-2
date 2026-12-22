package fr.miage.skull.services.api;

import fr.miage.skull.models.User;
import fr.miage.skull.services.AccountBannedException;

import java.util.Set;

/** Récupère le profil authentifié, sans transmettre de pseudo dans l’URL. */
public final class ApiProfileService {
    private final ApiClient client;

    public ApiProfileService(ApiClient client) {
        this.client = client;
    }

    private record ProfilDTO(Long id, String pseudo, Integer points, Integer monnaie, Boolean estBanni, Integer set, Set<Integer> setsPossedes) {}

    public User consulter(boolean administrateur) throws Exception {
        String reponse = client.requete("/api/membres/me", null, 200);
        ProfilDTO profil = client.json.readValue(reponse, ProfilDTO.class);
        if (profil == null || profil.id() == null || profil.pseudo() == null || profil.pseudo().isBlank()
                || profil.points() == null || profil.monnaie() == null || profil.estBanni() == null) {
            throw new IllegalStateException("Profil serveur incomplet.");
        }
        if (profil.estBanni()) throw new AccountBannedException();
        return new User("", profil.pseudo(), profil.monnaie(), profil.points(), administrateur, profil.id(), profil.set());
    }
}
