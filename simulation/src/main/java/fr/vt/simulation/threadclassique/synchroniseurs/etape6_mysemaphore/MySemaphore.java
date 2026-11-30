package fr.vt.simulation.threadclassique.synchroniseurs.etape6_mysemaphore;


public class MySemaphore {

    private final Object locking = new Object();
    private int permits;

    public MySemaphore(int permits) {
        if (permits < 0)
            throw new IllegalArgumentException("could not create parking");
        this.permits = permits;
    }

    public void acquire() throws InterruptedException {
        synchronized (locking) {
            while (permits == 0) {
                locking.wait();
            }
            permits--;
            // pas de notify : aucune place ne s'est libérée
        }
    }

    public void release() {
        synchronized (locking) {
            permits++;
            // un permis rendu = un seul thread à réveiller
            locking.notify();
        }
    }
}
