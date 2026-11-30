package fr.vt.simulation.virtualthread.demo0;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


/***
 *
 * Ce que vous allez observer à l'exécution :FixedThreadPool(200)Temps : $\approx 10\,000\text{ ms}$ (10 secondes), car $10\,000 / 200 = 50$ vagues de $200\text{ ms}$.Threads OS : plafonne autour de ~215 threads.VirtualThreadsTemps : $\approx 250\text{ à }400\text{ ms}$ (près de 25x plus rapide que le pool de 200 !), car les 10 000 attentes de 200 ms se font toutes en même temps.Threads OS : reste très bas (souvent 8 à 16 threads OS seulement, soit le nombre de cœurs CPU de votre machine !).CachedThreadPool (OS)Temps : rapide (~500-800 ms), mais à un coût énorme.Threads OS : monte à 10 000 threads OS.Mémoire réelle : Attention, MemoryMXBean ne voit que la mémoire gérée par la JVM (Heap + Metaspace). Or, chaque thread OS alloue sa propre pile native (~1 Mo par thread hors-JVM). Avec 10 000 threads OS, votre processus Java consomme ~10 Go de RAM réelle dans le Gestionnaire des tâches / htop, contre seulement quelques dizaines de Mo pour les Virtual Threads !Astuce pour voir la vraie RAM consommée : Lancez le programme avec la limite -Xmx512m et observez la colonne Mémoire (RSS) dans le Gestionnaire des tâches (Windows) ou top/htop (Linux/Mac) : le test 3 dépassera largement les 512 Mo à cause des piles natives des threads OS, alors que les Virtual Threads resteront tout petits.
 *
 *
 */
public class ComparaisonMemoireEtTempsVT {

    private static final Logger log = LoggerFactory.getLogger(ComparaisonMemoireEtTempsVT.class);

    private static final int NB_TACHES = 10_000;
    private static final long ATTENTE_RESEAU_MS = 200;

    public static void main(String[] args) throws InterruptedException {

        log.info("=== 1. Pool classique limité (200 threads OS) ===");
        tester("FixedThreadPool(200)", Executors.newFixedThreadPool(200));

        System.gc();
        Thread.sleep(500);

        log.info("=== 2. Virtual Threads (10 000 virtual threads) ===");
        tester("VirtualThreads", Executors.newVirtualThreadPerTaskExecutor());

        System.gc();
        Thread.sleep(500);

        log.info("=== 3. Threads OS illimités (CachedThreadPool - ATTENTION RAM) ===");
        // Essaie de créer 10 000 threads OS réels !
        tester("CachedThreadPool (OS)", Executors.newCachedThreadPool());
    }

    private static void tester(String nom, ExecutorService executor) {
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();

        // Réinitialise le pic de threads OS mesuré par la JVM
        threadBean.resetPeakThreadCount();
        long memoireAvant = getMemoireUtiliseeMo(memoryBean);

        Instant debut = Instant.now();

        try (executor) {
            for (int i = 0; i < NB_TACHES; i++) {
                executor.submit(() -> {
                    try {
                        // Simule un appel API / SQL bloquant de 200 ms
                        Thread.sleep(ATTENTE_RESEAU_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        } // Attend la fin des 10 000 tâches

        long dureeMs = Duration.between(debut, Instant.now()).toMillis();
        long memoireApres = getMemoireUtiliseeMo(memoryBean);
        int picThreadsOS = threadBean.getPeakThreadCount();

        log.info("[{}]", nom);
        log.info("  -> Temps total      : {} ms", dureeMs);
        log.info("  -> Pic Threads OS   : {} threads", picThreadsOS);
        log.info("  -> Mémoire Heap     : {} Mo -> {} Mo", memoireAvant, memoireApres);
    }

    private static long getMemoireUtiliseeMo(MemoryMXBean memoryBean) {
        long heap = memoryBean.getHeapMemoryUsage().getUsed();
        long nonHeap = memoryBean.getNonHeapMemoryUsage().getUsed();
        return (heap + nonHeap) / (1024 * 1024);
    }
}