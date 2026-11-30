package fr.vt.simulation.threadclassique.synchroniseurs.etape6_mysemaphore;

/** Sémaphore maison : un compteur de permis protégé par un verrou privé. */
class MySemaphore {

    private final Object lock = new Object();

    private int permits;

    MySemaphore(int permits) {
        if (permits < 0) {
            throw new IllegalArgumentException("nombre de permis invalide : " + permits);
        }
        this.permits = permits;
    }

    void acquire() throws InterruptedException {
        synchronized (lock) {
            // while : au réveil, un autre thread a pu prendre le permis avant nous
            while (permits == 0) {
                lock.wait();
            }
            permits--;
        }
    }

    void release() {
        synchronized (lock) {
            permits++;
            // notify suffit : un seul permis rendu, et tous les threads attendent la même chose
            lock.notify();
        }
    }
}
