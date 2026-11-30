package fr.vt.simulation.threadclassique.producteurconsommateur.etape1_waitnotify;


class Consumer extends Thread {

    private final BoundedBuffer buffer;
    private final int count;

    Consumer(BoundedBuffer buffer, int count) {
        this.buffer = buffer;
        this.count = count;
    }

    @Override
    public void run() {
        try {
            for (int i = 1; i <= count; i++) {
                buffer.consume();
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
