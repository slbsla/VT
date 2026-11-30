package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class Producer extends Thread {

    private static final Logger log = LoggerFactory.getLogger(Producer.class);

    private final MyBlockingQueue<Integer> queue;
    private final int first;
    private final int last;

    Producer(String name, MyBlockingQueue<Integer> queue, int first, int last) {
        super(name);
        this.queue = queue;
        this.first = first;
        this.last = last;
    }

    @Override
    public void run() {
        try {
            for (int i = first; i <= last; i++) {
                queue.put(i); // bloque si la file est pleine (contre-pression)
                log.info("{} : produit {}", getName(), i);
                Thread.sleep(100);
            }
            // Le producteur ne ferme pas la file : un autre producteur peut encore s'en servir
            log.info("{} : terminé", getName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}