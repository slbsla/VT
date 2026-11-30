package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyConsumer extends Thread {

    private static final Logger log = LoggerFactory.getLogger(MyConsumer.class);
    private final MyBlockingFifo<String> myBlockingFifo;

    public MyConsumer(MyBlockingFifo<String> myBlockingFifo) {
        this.myBlockingFifo = myBlockingFifo;
    }

    @Override
    public void run() {
        for (int i = 0; i < 10 ; i++) {
            try {
                myBlockingFifo.removeElement();
                log.info("an element is removed");
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
