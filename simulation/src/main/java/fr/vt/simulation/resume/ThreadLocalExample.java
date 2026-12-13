package fr.vt.simulation.resume;

public class ThreadLocalExample {

    //Chaque thread garde son propre contexte.
    private static final ThreadLocal<Integer> threadLocal = ThreadLocal.withInitial(() -> 0);

    // Exemple concret.
    // SecurityContextHolder.getContext().getAuthentication();

    /**
     *
     * Il permet de :
     * - Éviter de partager certaines variables entre threads.
     * - Éviter de passer un paramètre partout dans les méthodes.
     * - Conserver un contexte propre à un thread.
     *
     *
     * Thread local mutable
     */
     static void main(String[] args) {

        Thread t1 = new Thread(() -> {
            threadLocal.set(100);
            System.out.println("Thread 1: " + threadLocal.get());
        });

        Thread t2 = new Thread(() -> {
            System.out.println("Thread 2: " + threadLocal.get());
            threadLocal.set(200);
            System.out.println("Thread 2: " + threadLocal.get());
            threadLocal.remove();
            System.out.println("Thread 2: " + threadLocal.get());

        });

        t1.start();
        t2.start();
    }
}