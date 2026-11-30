package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;


class Consumer extends Thread {

    private static final Logger log = LoggerFactory.getLogger(Consumer.class);

    private final MyBlockingQueue<Integer> queue;

    private final List<Integer> received = new ArrayList<>();

    Consumer(String name, MyBlockingQueue<Integer> queue) {
        super(name);
        this.queue = queue;
    }

    @Override
    public void run() {
        try {
            Integer value;
            while ((value = queue.take()) != null) {
                received.add(value);
                log.info("{} : consommé {}", getName(), value);
                Thread.sleep(300);
            }
            log.info("{} : terminé (file fermée et vide)", getName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    List<Integer> received() {
        return received;
    }
}
