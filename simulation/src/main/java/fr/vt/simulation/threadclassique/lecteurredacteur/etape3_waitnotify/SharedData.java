package fr.vt.simulation.threadclassique.lecteurredacteur.etape3_waitnotify;

/** Donnée partagée, protégée par {@link MyReadWriteLock}. */
class SharedData {

    private final MyReadWriteLock lock = new MyReadWriteLock();

    private int version;

    void read() throws InterruptedException {
        lock.lockRead();
        try {
            System.out.println(Thread.currentThread().getName() + " lit : version " + version);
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
            System.out.println(Thread.currentThread().getName() + " écrit : version " + version);
        } finally {
            lock.unlockWrite();
        }
    }

    int version() {
        return version;
    }
}
