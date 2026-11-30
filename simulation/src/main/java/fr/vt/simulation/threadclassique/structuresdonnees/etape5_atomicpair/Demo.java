package fr.vt.simulation.threadclassique.structuresdonnees.etape5_atomicpair;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicInteger;

public class Demo {

    private static final Logger log = LoggerFactory.getLogger(Demo.class);

    private static final int PER_THREAD = 100_000;

    private static int counter = 0;

    private static final MyAtomicPairInteger atomicCounter = new MyAtomicPairInteger();

    public static void main(String[] args) throws InterruptedException {

        Thread t1 = new Thread(Demo::count);
        Thread t2 = new Thread(Demo::count);

        t1.start();
        t2.start();

        t1.join();
        t2.join();

        log.info("Attendu : {}", 2 * PER_THREAD * 2);
        log.info("int           : {}", counter);
        log.info("AtomicInteger : {}", atomicCounter.get());
    }

    private static void count() {
        for (int i = 0; i < PER_THREAD; i++) {
            counter=counter + 2 ;
            atomicCounter.incrementAndGet();
        }
    }
}
