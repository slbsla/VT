package fr.vt.simulation.virtualthread.demo0;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

public class LaverieVirtualThreadsDemo {

    private static final Logger log = LoggerFactory.getLogger(LaverieVirtualThreadsDemo.class);

    // 4 machines à laver disponibles en même temps
    private static final int NB_MACHINES = 4;
    // Durée simulée d'un lavage (ex. 100 ms au lieu d'1h)
    private static final long DUREE_LAVAGE_MS = 100;

    public static void main(String[] args) throws InterruptedException {

        int nombreClients = 500;

        log.info("=== 1. Pool classique TROP PETIT (ex. 3 threads pour 40 clients) ===");
        // Pertes : les threads sont peu nombreux et restent bloqués pendant Thread.sleep().
        // Même si des machines se libèrent, il faut attendre qu'un des 3 threads soit libre.
        executerLaverie(Executors.newFixedThreadPool(3), nombreClients);

        log.info("=== 2. Virtual Threads (1 virtual thread par client) ===");
        // Gains : chaque client a son propre virtual thread léger.
        // Pendant le "lavage" (attente bloquante), le thread virtuel se met en pause
        // sans monopoliser un thread OS, et reprend dès que c'est prêt.
        executerLaverie(Executors.newVirtualThreadPerTaskExecutor(), nombreClients);
    }

    private static void executerLaverie(ExecutorService executor, int nombreClients) {

        Semaphore machines = new Semaphore(NB_MACHINES);
        AtomicInteger lavagesTermines = new AtomicInteger(0);

        Instant debut = Instant.now();

        try (executor) {
            for (int i = 1; i <= nombreClients; i++) {
                executor.submit(() -> {
                    try {
                        // Le client attend qu'une des 4 machines soit libre
                        machines.acquire();
                        try {
                            // Simule le temps de lavage (opération bloquante)
                            Thread.sleep(DUREE_LAVAGE_MS);
                            lavagesTermines.incrementAndGet();
                        } finally {
                            // La machine est libérée pour le client suivant
                            machines.release();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        } // try-with-resources attend la fin de toutes les tâches (Java 19+)

        long dureeMs = Duration.between(debut, Instant.now()).toMillis();
        log.info("Clients servis : {} | Temps total : {} ms", lavagesTermines.get(), dureeMs);
    }
}