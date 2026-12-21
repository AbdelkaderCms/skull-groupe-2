package fr.miage.skull.Models;

// Les quatre actions possibles d'une IA 
public enum ActionIA {
    POSER_TUILE, // ajouter une tuile aléatoire sur sa pile
    ENCHERIR,    // lancer la première enchère
    SURENCHERIR, // augmenter l'enchère courante
    SE_RETIRER,   // passer, ne plus enchérir
    REVELATION
}