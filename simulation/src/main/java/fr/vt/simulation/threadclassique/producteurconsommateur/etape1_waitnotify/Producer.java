package fr.vt.simulation.threadclassique.producteurconsommateur.etape1_waitnotify;


class Producer extends Thread {

    private final BoundedBuffer buffer;
    private final int count;

    Producer(BoundedBuffer buffer, int count) {
        this.buffer = buffer;
        this.count = count;
    }

    @Override
    public void run() {
        try {
            for (int i = 1; i <= count; i++) {
                buffer.produce(i);
                Thread.sleep(500);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
