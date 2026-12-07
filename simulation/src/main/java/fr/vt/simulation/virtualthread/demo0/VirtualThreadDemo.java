package fr.vt.simulation.virtualthread.demo0;

import java.time.Instant;
import java.util.concurrent.*;

/***
 * 10 000 tâches peuvent être lancées simultanément.
 * Chaque tâche dispose de son propre Virtual Thread.
 * Les Virtual Threads consomment beaucoup moins de ressources que les threads classiques.
 * Pendant Thread.sleep(), le thread virtuel libère le thread physique pour exécuter d'autres tâches.
 */
public class VirtualThreadDemo {
    public static void main(String[] args) throws Exception {

        Runtime runtime = Runtime.getRuntime();
        System.gc();
        Thread.sleep(500);

        long memoryBefore = runtime.totalMemory() - runtime.freeMemory();
        long start = System.currentTimeMillis();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 10000; i++) {
                executor.submit(() -> {
                    try {
                        Thread.sleep(1000);
                        System.out.println("Tâche terminée : " + Thread.currentThread());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        }

        long end = System.currentTimeMillis();
        long memoryAfter = runtime.totalMemory() - runtime.freeMemory();

        System.out.println("Virtual Threads");
        System.out.println("Temps : " + (end - start) + " ms");
        System.out.println("Mémoire Delta : " + (memoryAfter -  memoryBefore) / 1024 / 1024 + " Mo");

    }
}
