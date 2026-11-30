package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyProducer extends Thread {

    private static final Logger log = LoggerFactory.getLogger(MyProducer.class);
    private final MyBlockingFifo<String> myBlockingFifo;

    public MyProducer(MyBlockingFifo<String> myBlockingFifo) {
        this.myBlockingFifo = myBlockingFifo;
    }

    @Override
    public void run() {
        for (int i = 0; i < 10 ; i++) {
            try {
                myBlockingFifo.addElement("a");
                log.info("an element is added");
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
