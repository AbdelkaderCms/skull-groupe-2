package fr.miage.skull.models;

/**
 * Un signalement en attente. Les identifiants peuvent manquer dans une ancienne réponse API.
 */
public record Report(Long id, Long idMembre, String joueur, String motif) {
}
