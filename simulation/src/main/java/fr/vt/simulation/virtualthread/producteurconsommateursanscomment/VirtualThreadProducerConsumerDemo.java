package fr.vt.simulation.virtualthread.producteurconsommateursanscomment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class VirtualThreadProducerConsumerDemo {

    private static final Logger log = LoggerFactory.getLogger(VirtualThreadProducerConsumerDemo.class);
    static final int POISON_PILL = -1;
//    private static final int QUEUE_CAPACITY = 3;
//    private static final int NB_PRODUCERS = 2;
//    private static final int NB_CONSUMERS = 2;
//    private static final int ITEMS_PER_PRODUCER = 5;
    private static final int NB_MASSIVE_CONSUMERS = 10_000;

    public static void main(String[] args) throws InterruptedException {
        //smallPipeline();
        thousandsOfConsumers();
    }

//    private static void smallPipeline() throws InterruptedException {
//
//        log.info("=== Partie 1 : {} producteurs, {} consommateurs, file de {} places ===",
//                NB_PRODUCERS,
//                NB_CONSUMERS,
//                QUEUE_CAPACITY
//        );
//
//        BlockingQueue<Integer> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
//        AtomicInteger consumedCount = new AtomicInteger();
//
//        ThreadFactory producerFactory = Thread.ofVirtual().name("producteur-", 1).factory();
//        ThreadFactory consumerFactory = Thread.ofVirtual().name("consommateur-", 1).factory();
//
//        try (ExecutorService consumers = Executors.newThreadPerTaskExecutor(consumerFactory)) {
//
//            for (int i = 0; i < NB_CONSUMERS; i++) {
//                consumers.submit(new Consumer(queue, consumedCount));
//            }
//
//            try (ExecutorService producers = Executors.newThreadPerTaskExecutor(producerFactory)) {
//                for (int i = 1; i <= NB_PRODUCERS; i++) {
//                    producers.submit(new Producer(queue, i * 100, ITEMS_PER_PRODUCER));
//                }
//            }
//
//            for (int i = 0; i < NB_CONSUMERS; i++) {
//                queue.put(POISON_PILL);
//            }
//        }
//        log.info("Articles consommés : {} (attendu : {})",
//                consumedCount.get(),
//                NB_PRODUCERS * ITEMS_PER_PRODUCER
//        );
//    }

    private static void thousandsOfConsumers() throws InterruptedException {
        log.info("=== Partie 2 : {} consommateurs en attente sur take() ===", NB_MASSIVE_CONSUMERS);
        BlockingQueue<Integer> queue = new LinkedBlockingQueue<>();
        AtomicInteger consumedCount = new AtomicInteger();
        Instant start = Instant.now();
        try (ExecutorService consumers = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int c = 0; c < NB_MASSIVE_CONSUMERS; c++) {
                consumers.submit(() -> {
                    try {
                        queue.take();
                        consumedCount.incrementAndGet();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }

            Thread.sleep(Duration.ofSeconds(1));

            log.info("{} consommateurs bloqués sur take() | threads OS vivants dans la JVM : {}",
                    NB_MASSIVE_CONSUMERS,
                    ManagementFactory.getThreadMXBean().getThreadCount()
            );

            for (int i = 0; i < NB_MASSIVE_CONSUMERS; i++) {
                queue.put(i);
            }
        }
        log.info("Articles consommés : {} (attendu : {}) en {} ms",
                consumedCount.get(),
                NB_MASSIVE_CONSUMERS,
                Duration.between(start, Instant.now()).toMillis()
        );
    }

//    static String carrier() {
//        String description = Thread.currentThread().toString();
//        int atIndex = description.lastIndexOf('@');
//        return atIndex < 0 ? "aucun (thread classique)" : description.substring(atIndex + 1);
//    }
}
