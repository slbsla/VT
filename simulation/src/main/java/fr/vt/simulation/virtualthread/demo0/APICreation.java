package fr.vt.simulation.virtualthread.demo0;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.stream.IntStream;

public class APICreation {

    private static final Logger log = LoggerFactory.getLogger(APICreation.class);

    public static void main(String[] args) {

        // 1. Démarrage direct
        Thread vt = Thread.startVirtualThread(() -> traiter());

        // 2. Builder (nommage, démarrage différé)
        Thread vt2 = Thread.ofVirtual().name("worker-", 0).start(() -> traiter()); // worker-0
        Thread pasDemarre = Thread.ofVirtual().unstarted(() -> traiter());

        // 3. Fabrique de threads (pour les bibliothèques qui attendent une ThreadFactory)
        ThreadFactory factory = Thread.ofVirtual().name("vt-", 0).factory();

        // 4. ExecutorService : la façon la plus courante
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 10_000; i++) {
                int id = i;
                executor.submit(() -> appelerApi(id));
            }
        } // close() attend la fin des 10 000 tâches

        // Test
        boolean v = Thread.currentThread().isVirtual();

        log.info("hi");
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, 100_000).forEach(i ->
                    executor.submit(() -> {
                                Thread.sleep(Duration.ofSeconds(1));
                                return i;
                            }
                    ));
        }
        log.info("ih");

// Environ 1 seconde au total. Avec un pool fixe de 200 threads : environ 500 secondes.

    }

    private static Object appelerApi(int id) {
        return null;
    }

    private static void traiter() {
    }
}
