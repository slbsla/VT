package fr.vt.simulation.threadclassique.lecteurredacteur.etape3_waitnotify;

/** Verrou maison : plusieurs lecteurs ou un seul rédacteur, avec priorité aux rédacteurs. */
class MyReadWriteLock {

    private final Object monitor = new Object();

    private int readers;
    private boolean writing;
    private int waitingWriters;

    void lockRead() throws InterruptedException {
        synchronized (monitor) {
            // waitingWriters > 0 : un nouveau lecteur laisse passer les rédacteurs qui attendent
            while (writing || waitingWriters > 0) {
                monitor.wait();
            }
            readers++;
        }
    }

    void unlockRead() {
        synchronized (monitor) {
            readers--;
            if (readers == 0) {
                // notifyAll : lecteurs et rédacteurs attendent ici, notify pourrait réveiller un lecteur pour rien
                monitor.notifyAll();
            }
        }
    }

    void lockWrite() throws InterruptedException {
        synchronized (monitor) {
            waitingWriters++;
            try {
                while (writing || readers > 0) {
                    monitor.wait();
                }
                writing = true;
            } catch (InterruptedException e) {
                // Ce rédacteur abandonne : réveiller les lecteurs qui n'attendaient qu'à cause de lui
                monitor.notifyAll();
                throw e;
            } finally {
                waitingWriters--;
            }
        }
    }

    void unlockWrite() {
        synchronized (monitor) {
            writing = false;
            monitor.notifyAll();
        }
    }
}
