package fr.miage.skull.utils;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Exécute les opérations potentiellement longues hors du thread graphique.
 */
public final class Background {
    public static <T> void executer(Callable<T> operation, Consumer<T> succes, Consumer<Throwable> echec) {
        // La tâche effectue le travail en arrière-plan ; les callbacks JavaFX reviennent sur le thread graphique.
        Task<T> tache = new Task<>() {
            protected T call() throws Exception {
                return operation.call();
            }
        };
        tache.setOnSucceeded(evenement -> succes.accept(tache.getValue()));
        tache.setOnFailed(evenement -> echec.accept(tache.getException()));
        Thread fil = new Thread(tache, "skull-api");
        // Le thread ne doit pas empêcher la fermeture de l’application.
        fil.setDaemon(true);
        fil.start();
    }
}
