package fr.vt.simulation.virtualthread.producteurconsommateursanscomment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

class Consumer implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(Consumer.class);

    private final BlockingQueue<Integer> queue;
    private final AtomicInteger consumedCount;

    Consumer(BlockingQueue<Integer> queue, AtomicInteger consumedCount) {
        this.queue = queue;
        this.consumedCount = consumedCount;
    }

    @Override
    public void run() {
        try {
            while (true) {
                String carrierBefore = Thread.currentThread().getName() ;
                int item = queue.take();
                if (item == VirtualThreadProducerConsumerDemo.POISON_PILL) {
                    log.info("{} reçoit la poison pill : il s'arrête", Thread.currentThread().getName());
                    return;
                }
                Thread.sleep(100);
                consumedCount.incrementAndGet();
                log.info("traite {} | porteur avant take : {} | après take + traitement : {}",
                        item, carrierBefore, Thread.currentThread().getName());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
