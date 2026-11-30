package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CustomQueueProducerConsumerDemo {

    private static final Logger log = LoggerFactory.getLogger(CustomQueueProducerConsumerDemo.class);

    private static final long TIMEOUT_MS = 2_000;

    public static void main(String[] args) throws InterruptedException {
        boolean ok = testFullFlow();
        ok &= testCloseWakesConsumers();
        ok &= testCloseWakesProducer();
        log.info(ok ? "Tous les tests : OK" : "Au moins un test : ÉCHEC");
    }

    private static boolean testFullFlow() throws InterruptedException {
        log.info("--- Test 1 : 2 producteurs, 2 consommateurs, capacité 5 ---");
        MyBlockingQueue<Integer> queue = new MyBlockingQueue<>(5);
        Producer p1 = new Producer("Producteur 1", queue, 1, 10);
        Producer p2 = new Producer("Producteur 2", queue, 11, 20);
        Consumer c1 = new Consumer("Consommateur 1", queue);
        Consumer c2 = new Consumer("Consommateur 2", queue);

        p1.start();
        p2.start();
        c1.start();
        c2.start();

        // Ordre important : fermer avant la fin des producteurs ferait échouer leurs put()
        p1.join();
        p2.join();
        log.info("main : producteurs terminés, fermeture de la file");
        queue.close(); // un seul appel suffit, quel que soit le nombre de consommateurs
        c1.join();
        c2.join();

        // Pas de vérification de l'ordre global : il dépend de l'entrelacement des deux consommateurs
        List<Integer> received = new ArrayList<>(c1.received());
        received.addAll(c2.received());
        Collections.sort(received);

        List<Integer> expected = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            expected.add(i);
        }
        return report("Test 1 (20 éléments, ni perte ni doublon)", received.equals(expected),
                "reçu (trié) " + received);
    }

    private static boolean testCloseWakesConsumers() throws InterruptedException {
        log.info("--- Test 2 : close() avec 2 consommateurs en attente ---");
        MyBlockingQueue<Integer> queue = new MyBlockingQueue<>(1);
        boolean[] gotNull = new boolean[2]; // une case par thread, lue après la fin du thread
        Thread[] consumers = new Thread[2];
        for (int i = 0; i < consumers.length; i++) {
            int index = i;
            consumers[i] = startDaemon(() -> {
                try {
                    gotNull[index] = queue.take() == null;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        boolean waiting = awaitWaiting(consumers[0]) & awaitWaiting(consumers[1]);
        queue.close();
        boolean finished = joinWithTimeout(consumers[0]) & joinWithTimeout(consumers[1]);

        boolean success = waiting && finished && gotNull[0] && gotNull[1];
        return report("Test 2 (les 2 take() renvoient null)", success,
                "en attente avant close = " + waiting + ", terminés après close = " + finished);
    }

    private static boolean testCloseWakesProducer() throws InterruptedException {
        log.info("--- Test 3 : close() avec 1 producteur en attente ---");
        MyBlockingQueue<Integer> queue = new MyBlockingQueue<>(1);
        queue.put(1); // la file est pleine
        boolean[] rejected = new boolean[1];
        Thread producer = startDaemon(() -> {
            try {
                queue.put(2); // attend une place, puis échoue à la fermeture
            } catch (IllegalStateException e) {
                rejected[0] = true;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        boolean waiting = awaitWaiting(producer);
        queue.close();
        boolean finished = joinWithTimeout(producer);
        if (!waiting || !finished || !rejected[0]) {
            return report("Test 3 (put() refusé, élément présent conservé)", false,
                    "en attente avant close = " + waiting + ", terminé après close = " + finished
                            + ", ou put() en attente non refusé");
        }

        Integer remaining = queue.take();
        Integer end = queue.take();
        boolean newPutRejected = false;
        try {
            queue.put(3);
        } catch (IllegalStateException e) {
            newPutRejected = true;
        }

        boolean success = Integer.valueOf(1).equals(remaining) && end == null && newPutRejected;
        return report("Test 3 (put() refusé, élément présent conservé)", success,
                "élément restant = " + remaining + ", take suivant = " + end
                        + ", nouveau put refusé = " + newPutRejected);
    }

    private static Thread startDaemon(Runnable task) {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private static boolean awaitWaiting(Thread thread) throws InterruptedException {
        long deadline = System.nanoTime() + TIMEOUT_MS * 1_000_000;
        while (thread.getState() != Thread.State.WAITING) {
            if (System.nanoTime() - deadline >= 0) {
                return false;
            }
            Thread.sleep(10);
        }
        return true;
    }

    private static boolean joinWithTimeout(Thread thread) throws InterruptedException {
        thread.join(TIMEOUT_MS);
        return !thread.isAlive();
    }

    private static boolean report(String name, boolean success, String details) {
        log.info("{} : {}", name, success ? "OK" : "ÉCHEC : " + details);
        return success;
    }
}
