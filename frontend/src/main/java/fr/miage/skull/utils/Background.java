package fr.miage.skull.utils;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Exécute les opérations potentiellement longues hors du thread graphique. */
public final class Background {
    public static <T> void run(Callable<T> call, Consumer<T> ok, Consumer<Throwable> fail) {
        // La tâche effectue le travail en arrière-plan ; les callbacks JavaFX reviennent sur le thread graphique.
        Task<T> task = new Task<>() {
            protected T call() throws Exception {
                return call.call();
            }
        };
        task.setOnSucceeded(e -> ok.accept(task.getValue()));
        task.setOnFailed(e -> fail.accept(task.getException()));
        Thread thread = new Thread(task, "skull-api");
        // Le thread ne doit pas empêcher la fermeture de l’application.
        thread.setDaemon(true);
        thread.start();
    }
}
