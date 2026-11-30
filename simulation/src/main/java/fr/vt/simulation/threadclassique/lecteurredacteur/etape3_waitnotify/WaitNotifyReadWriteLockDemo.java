package fr.vt.simulation.threadclassique.lecteurredacteur.etape3_waitnotify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Démo MyReadWriteLock : 3 lecteurs et 2 rédacteurs, 3 opérations chacun.
 *
 * À observer : des lectures peuvent se chevaucher, les écritures se font une par une, et la version finale vaut toujours 6.
 *
 * Lancer : {@code mvn -q compile exec:java -Dexec.mainClass=fr.vt.simulation.threadclassique.lecteurredacteur.etape3_waitnotify.WaitNotifyReadWriteLockDemo}
 */
public class WaitNotifyReadWriteLockDemo {

    private static final Logger log = LoggerFactory.getLogger(WaitNotifyReadWriteLockDemo.class);

    public static void main(String[] args) throws InterruptedException {
        SharedData sharedData = new SharedData();

        List<Thread> threads = List.of(
                new Reader(sharedData, "Reader-1"),
                new Reader(sharedData, "Reader-2"),
                new Reader(sharedData, "Reader-3"),
                new Writer(sharedData, "Writer-1"),
                new Writer(sharedData, "Writer-2"));

        for (Thread t : threads) {
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        log.info("Version finale : {} (attendu : 6)", sharedData.version());
    }
}
