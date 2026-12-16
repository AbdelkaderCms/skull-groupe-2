package fr.miage.skull.services.api;

import fr.miage.skull.models.AvailableGame;
import fr.miage.skull.models.CreatedGame;
import fr.miage.skull.services.GameService;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Collections;

/** Adaptation du contrat REST des parties aux modèles du frontend. */
public final class ApiGameService implements GameService {
    private final ApiClient client;
    private record JoueurDTO(Long id, String pseudo, Boolean estMembre) {}
    private record PartieDTO(Long id, List<JoueurDTO> pseudoJoueurs, Integer nbJoueurs, Integer nbIA, Long idHote) {}

    public ApiGameService(ApiClient client) {
        this.client = client;
    }

    @Override
    public CreatedGame creer(String pseudo, int nbJoueurs, int nbIA) throws Exception {
        if (nbJoueurs < 3 || nbJoueurs > 6 || nbIA < 0 || nbIA >= nbJoueurs)
            throw new IllegalArgumentException("Nombre de joueurs ou IA invalide");
        var corps = client.json.writeValueAsString(Map.of("nbJoueurs", nbJoueurs, "nbIA", nbIA));
        var dto = client.json.readValue(client.requete("/api/game", corps, 201), PartieDTO.class);
        var partie = convertir(dto);
        if (partie.nbJoueurs() != nbJoueurs || partie.nbIA() != nbIA || !partie.pseudoJoueurs().contains(pseudo))
            throw new IllegalStateException("Partie créée, réponse incohérente : vérifier avant de réessayer.");
        return partie;
    }

    @Override
    public List<AvailableGame> disponibles() throws Exception {
        var parties = client.json.readValue(client.requete("/api/game/parties", null, 200), PartieDTO[].class);
        return java.util.Arrays.stream(parties).map(dto -> {
            var partie = convertir(dto);
            return new AvailableGame(partie.id(), partie.hote(), partie.pseudoJoueurs().size(),
                    partie.nbJoueurs(), partie.nbIA());
        }).filter(partie -> partie.rejoints() < partie.capacite()).toList();
    }

    @Override
    public CreatedGame consulter(long id) throws Exception {
        var dto = client.json.readValue(client.requete("/api/game/parties/" + id, null, 200), PartieDTO.class);
        var partie = convertir(dto);
        if (partie.id() != id) throw new IllegalStateException("Identifiant de partie incohérent.");
        return partie;
    }

    @Override
    public CreatedGame rejoindre(long id, String pseudo) throws Exception {
        client.requete("PATCH", "/api/game/parties/" + id + "/joueur", null, 204);
        var partie = consulter(id);
        if (!partie.pseudoJoueurs().contains(pseudo))
            throw new IllegalStateException("Participation non confirmée par le serveur.");
        return partie;
    }

    @Override
    public void quitter(long id, String pseudo) throws Exception {
        client.requete("PATCH", "/api/game/" + id + "/quitter", null, 204);
    }

    private CreatedGame convertir(PartieDTO dto) {
        if (dto == null || dto.id() == null || dto.id() <= 0 || dto.nbJoueurs() == null || dto.nbIA() == null
                || dto.nbJoueurs() < 3 || dto.nbJoueurs() > 6 || dto.nbIA() < 0 || dto.nbIA() >= dto.nbJoueurs()
                || dto.pseudoJoueurs() == null || dto.pseudoJoueurs().size() > dto.nbJoueurs())
            throw new IllegalStateException("Réponse de partie incohérente (vérifier nbJoueurs et nbIA côté serveur).");
        var pseudos = new LinkedHashSet<String>();
        var pseudosIA = new LinkedHashSet<String>();
        for (var joueur : dto.pseudoJoueurs()) {
            if (joueur == null || joueur.id() == null || joueur.pseudo() == null || joueur.pseudo().isBlank()
                    || joueur.estMembre() == null || !pseudos.add(joueur.pseudo()))
                throw new IllegalStateException("Participant invalide dans la réponse serveur.");
            if (!joueur.estMembre()) pseudosIA.add(joueur.pseudo());
        }
        // Le serveur identifie l’hôte ; aucune déduction à partir de l’ordre des joueurs.
        // Si le champ n’est pas encore fourni (ou que l’hôte est parti), on l’indique à l’écran.
        String hote = dto.pseudoJoueurs().stream()
                .filter(joueur -> Boolean.TRUE.equals(joueur.estMembre()) && joueur.id().equals(dto.idHote()))
                .map(JoueurDTO::pseudo)
                .findFirst().orElse("");
        return new CreatedGame(dto.id(), Collections.unmodifiableSet(pseudos), dto.nbJoueurs(), dto.nbIA(), hote, Collections.unmodifiableSet(pseudosIA));
    }
}
