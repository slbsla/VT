package fr.vt.simulation.virtualthread.producteurconsommateursanscomment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.BlockingQueue;

class Producer implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(Producer.class);
    private final BlockingQueue<Integer> queue;
    private final int firstItem;
    private final int itemCount;

    Producer(BlockingQueue<Integer> queue, int firstItem, int itemCount) {
        this.queue = queue;
        this.firstItem = firstItem;
        this.itemCount = itemCount;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < itemCount; i++) {
                int item = firstItem + i;
                String carrierBefore = Thread.currentThread().getName();
                queue.put(item);
                log.info("dépose {} | porteur avant put : {} | après : {}",
                        item,
                        carrierBefore,
                        Thread.currentThread().getName()
                );
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
