package fr.vt.simulation.threadclassique.structuresdonnees.etape6_concurrentqueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static final int NB_ELEMENTS = 1_000;

    public static void main(String[] args) throws InterruptedException {
        MyConcurrentQueue queue = new MyConcurrentQueue();

        // Pas de log dans les boucles : il ralentirait les threads
        Runnable addTask = () -> {
            for (int i = 0; i < NB_ELEMENTS; i++) {
                queue.add("element-" + i);
            }
        };
        Runnable retrieveTask = () -> {
            for (int i = 0; i < NB_ELEMENTS; i++) {
                queue.retrieve();
            }
        };

        // 1. Deux threads ajoutent en même temps
        runTwice(addTask);
        log.info("Taille après les ajouts : {} (attendu : {})", queue.size(), 2 * NB_ELEMENTS);

        // 2. Deux threads retirent en même temps
        runTwice(retrieveTask);
        log.info("Taille après les retraits : {} (attendu : 0)", queue.size());
    }

    // Lance la tâche dans deux threads et attend leur fin
    private static void runTwice(Runnable task) throws InterruptedException {
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }
}
