package fr.vt.simulation.virtualthread.demo0;

public class OSThreadDemo {
    public static void main(String[] args) throws Exception {

        Runtime runtime = Runtime.getRuntime();
        System.gc();
        Thread.sleep(500);
        long memoryBefore = runtime.totalMemory() - runtime.freeMemory();
        long start = System.currentTimeMillis();


        Thread[] threads = new Thread[10000];

        for (int i = 0; i < 10000; i++) {
            threads[i] = new Thread(() -> {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            threads[i].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        long end = System.currentTimeMillis();
        long memoryAfter = runtime.totalMemory() - runtime.freeMemory();

        System.out.println("OS Threads");
        System.out.println("Temps : " + (end - start) + " ms");
        System.out.println("Mémoire Delta : " + (memoryAfter -  memoryBefore) / 1024 / 1024 + " Mo");

    }
}
