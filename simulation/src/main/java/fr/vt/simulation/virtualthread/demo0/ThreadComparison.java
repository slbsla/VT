package fr.vt.simulation.virtualthread.demo0;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class ThreadComparison {

    public static void main(String[] args) throws Exception {

        int tasks = 10000;
        int threads = 200;

        AtomicBoolean running = new AtomicBoolean(true);
        AtomicLong peakMemory = new AtomicLong(0);

        System.gc();
        Thread.sleep(500);

        long initialMemory = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        Thread monitor = new Thread(() -> {
            while (running.get()) {
                long memory = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
                peakMemory.accumulateAndGet(memory, Math::max);
                try {
                    Thread.sleep(10);
                    System.out.println("Tâche terminée : " + Thread.currentThread());
                } catch (InterruptedException e) {
                    break;
                }
            }
        });

        monitor.start();

        long start = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(threads);

        for (int i = 0; i < tasks; i++) {
            executor.submit(() -> {
                try {
                    Thread.sleep(1000);
                    System.out.println("Tâche terminée : " + Thread.currentThread());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.MINUTES);

        long elapsed = System.currentTimeMillis() - start;

        running.set(false);
        monitor.join();

        long finalMemory = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        System.out.println("Threads classiques");
        System.out.println("Tâches : " + tasks);
        System.out.println("Threads : " + threads);
        System.out.println("Temps : " + elapsed + " ms");
        System.out.println("Mémoire initiale : " + initialMemory / 1024 / 1024 + " Mo");
        System.out.println("Pic mémoire Java : " + peakMemory.get() / 1024 / 1024 + " Mo");
        System.out.println("Mémoire finale : " + finalMemory / 1024 / 1024 + " Mo");
    }
}
