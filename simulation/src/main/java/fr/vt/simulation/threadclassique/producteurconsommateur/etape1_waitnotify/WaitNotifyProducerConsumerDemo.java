package fr.vt.simulation.threadclassique.producteurconsommateur.etape1_waitnotify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class WaitNotifyProducerConsumerDemo {

    private static final Logger log = LoggerFactory.getLogger(WaitNotifyProducerConsumerDemo.class);

    private static final int ELEMENTS = 10;

    public static void main(String[] args) throws InterruptedException {

        BoundedBuffer buffer = new BoundedBuffer();

        Producer producer = new Producer(buffer, ELEMENTS);
        Consumer consumer = new Consumer(buffer, ELEMENTS);

        producer.start();
        consumer.start();

        producer.join();
        consumer.join();

        log.info("Application terminée");
    }
}
