package fr.vt.simulation.threadclassique.lecteurredacteur.etape3_waitnotify;

/** Thread qui modifie la donnée partagée 3 fois. */
class Writer extends Thread {

    private final SharedData sharedData;

    Writer(SharedData sharedData, String name) {
        super(name);
        this.sharedData = sharedData;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < 3; i++) {
                sharedData.write();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
