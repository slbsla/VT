package fr.vt.simulation.threadclassique.lecteurredacteur.etape3_waitnotify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Donnée partagée, protégée par {@link MyReadWriteLock}. */
class SharedData {

    private static final Logger log = LoggerFactory.getLogger(SharedData.class);

    private final MyReadWriteLock lock = new MyReadWriteLock();

    private int version;

    void read() throws InterruptedException {
        lock.lockRead();
        try {
            log.info("{} lit : version {}", Thread.currentThread().getName(), version);
            Thread.sleep(300);
        } finally {
            lock.unlockRead();
        }
    }

    void write() throws InterruptedException {
        lock.lockWrite();
        try {
            int current = version;
            Thread.sleep(300);
            version = current + 1;
            log.info("{} écrit : version {}", Thread.currentThread().getName(), version);
        } finally {
            lock.unlockWrite();
        }
    }

    int version() {
        return version;
    }
}
