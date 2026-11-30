package fr.vt.simulation.threadclassique.lecteurredacteur.etape3_waitnotify;

/** Thread qui lit la donnée partagée 3 fois. */
class Reader extends Thread {

    private final SharedData sharedData;

    Reader(SharedData sharedData, String name) {
        super(name);
        this.sharedData = sharedData;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < 3; i++) {
                sharedData.read();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
