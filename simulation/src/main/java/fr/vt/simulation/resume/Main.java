package fr.vt.simulation.resume;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.IntStream;

public class Main {


    public static void main(String[] args) throws ExecutionException, InterruptedException, BrokenBarrierException {

        // Création thread 01
        class Task implements Runnable {
            @Override
            public void run() {
                IntStream.range(0, 10).forEach(System.out::println);
            }
        }
        new Thread(new Task(), "my-th").start();
        // Création thread 02
        new Thread(() -> IntStream.range(10, 20).forEach(System.out::println)).start();
        // Création thread 03
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Callable<Integer> callable = () -> IntStream.range(1, 100000).sum();
        Future<Integer> future = executor.submit(callable);
        System.out.println(future.get());

        executor.shutdown();
        // end

        // rendre thread daemon : avant start() ; la JVM ne l'attend pas
        Thread t = new Thread(() -> IntStream.range(10, 20).forEach(System.out::println));
        t.setDaemon(true);
        t.join();  // attend la fin de t (InterruptedException)
        t.interrupt();  // positionne le drapeau d'interruption
        System.out.println("State: " + t.getState()
                + " IS ALIVE : " + t.isAlive()
                + " INTERRUPTED:  " + t.isInterrupted());
        // states : NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED

        // best pratiques
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Objet method -- utiliser dans un context d'attente et de sigalemment
        /****
         *
         * final Object lock = new Object();
         *         boolean ready = true;
         *         //wait
         *         synchronized (lock) {
         *             while (!ready) {
         *                 lock.wait();
         *             }
         *         }
         *         //signal
         *         synchronized (lock) {
         *                 ready = true;
         *                 lock.notifyAll();            // notify() réveille un seul thread
         *         }
         *
         */
        /////// end Object.


        /// Re entrance lock

        ReentrantLock reentrantLock = new ReentrantLock(true);
        reentrantLock.lock();
        try {
            // section critique
            count++;
        } finally {
            // toujours dans finally
            reentrantLock.unlock();
        }
        // retry apres 1 time out
        if (reentrantLock.tryLock(1, TimeUnit.SECONDS)) {
            // lock authorise
            try { /* ... */ }
            finally { reentrantLock.unlock(); }
        } else {
            /* abandon ou nouvel essai */
        }

        /// END Re entrance lock

        //ReentrantReadWriteLock
        ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
        rwLock.readLock().lock();
        try {  } finally { rwLock.readLock().unlock(); }
        rwLock.writeLock().lock();
        try { } finally { rwLock.writeLock().unlock(); }
        //ReentrantReadWriteLock End

        // Semaphore start
        Semaphore semaphore = new Semaphore(3);
        semaphore.acquire(); //InterruptedException si pas de permis
        try { /* accès limité à 3 threads */ }
        finally { semaphore.release(); }
        // retry
        semaphore.tryAcquire();
        semaphore.tryAcquire(1, TimeUnit.SECONDS);
        semaphore.availablePermits();
        // Semaphore End

        //CountDownLatch start,
        // compteur à usage unique
        CountDownLatch latch = new CountDownLatch(1);
        // dans chaque worker
        latch.countDown();
        // dans le thread qui attend
        latch.await();  // bloque jusqu'à 0 (InterruptedException)
        latch.await(5, TimeUnit.SECONDS);
        // CountDownLatch end

        //CyclicBarrier
        CyclicBarrier barrier = new CyclicBarrier(1, () -> System.out.println("tous arrivés"));
        // dans chacun des 3 threads
        barrier.await();
        //CyclicBarrier end

        //Exchanger
        /*

        Exchanger<String> ex = new Exchanger<>();
        // thread A
        String recus = ex.exchange("de A");

         */
        //End


        // Start Atomic Object.
        record Point(int x, int y) {}

        AtomicInteger n = new AtomicInteger(0);
        LongAdder trigger = new LongAdder();
        AtomicReference<Point> reference = new AtomicReference<>(new Point(0, 0));


        n.incrementAndGet();// ++n
        n.getAndIncrement();// n++
        n.compareAndSet(5, 6);
        n.accumulateAndGet(3, Integer::sum);

        trigger.increment();
        trigger.sum();

        reference.compareAndSet(new Point(1,1), new Point(2, 2));
        reference.updateAndGet(p -> new Point(p.x() + 1, p.y()));

        // End Atomic Object.

        // Start ConcurrentHashMap
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        map.put("a", 1);
        System.out.println(map.get("a"));
        System.out.println(map.getOrDefault("b", 0));

        map.putIfAbsent("a", 2);  // atomique
        map.computeIfAbsent("c", k -> 3);    // atomique
        map.merge("mot", 1, Integer::sum);    // compteur de mots atomique
        map.forEach((k, v) -> System.out.println(k + "=" + v));
        // End ConcurrentHashMap


        // Start ArrayBlockingQueue
        // bornée
        BlockingQueue<String> queue = new ArrayBlockingQueue<>(10);
        queue.put("x"); // bloque si pleine (InterruptedException)
        queue.take();  // bloque si vide
        queue.offer("y");  // insert, no blocking but false if full
        queue.poll(); // Retrieves and removes the head of this queue, or returns null if this queue is empty.
        queue.peek(); //Retrieves, but does not remove, the head of this queue, or returns null if this queue is empty.
        queue.size();
        queue.remainingCapacity();
        // LinkedBlockingQueue : mêmes méthodes, deux verrous (put / take)
        // End ArrayBlockingQueue

        // Autres collections thread-safe
        List<String> stringCopyOnWriteArrayList = new CopyOnWriteArrayList<>(); // beaucoup de lectures, peu d'écritures
        Queue<String> concurrentLinkedQueue = new ConcurrentLinkedQueue<>();    // non bloquante : offer / poll
        List<String> synchronizedList = Collections.synchronizedList(new ArrayList<>());      // un verrou global
        // Autres collections thread-safe

        // ExecutorService DEBUT

        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            pool.execute(() -> System.out.println("i'm working.."));
            Future<Integer> integerFuture = pool.submit(() -> 47);
            List<Future<Integer>> all = pool.invokeAll(List.of(() -> 1, () -> 2));
            System.out.println("integerFuture : "  + integerFuture.get());
            all.forEach(a -> System.out.println(a.isDone()));
        } finally {
            pool.shutdown();
        }

        ExecutorService io = Executors.newFixedThreadPool(10);   // sinon ForkJoinPool.commonPool()

        CompletableFuture<Integer> cf = CompletableFuture
                .supplyAsync(() -> 21, io)
                .thenApply(x -> x * 2)
                .exceptionally(e -> -1);

        //  ExecutorService FIN

        //Créer / lancer un virtual thread

        // crée et démarre
        Thread vt1 = Thread.startVirtualThread(() -> System.out.println("i'm working as virtual thread"));
        Thread vt2 = Thread.ofVirtual().name("vt", 0).start(() -> System.out.println("i'm working as virtual thread"));
        Thread vt3 = Thread.ofVirtual().unstarted(() -> System.out.println("i'm not working as virtual thread"));
        // using factory
        ThreadFactory factory = Thread.ofVirtual().factory();
        try (ExecutorService ex = Executors.newThreadPerTaskExecutor(factory)) {
            // un VT par tâche
            IntStream.range(0, 100).forEach(i -> ex.submit(() -> System.out.println("i:" + i)));
        }   // attend toutes les tâches
        System.out.println(Thread.currentThread().isVirtual());
        Thread platforme = Thread.ofPlatform().name("os").start(() -> System.out.println()); // thread plateforme



        ///ScopedValue (final Java 25, preview Java 21)
        final ScopedValue<String> USER = ScopedValue.newInstance();
        ScopedValue.where(USER, "alice").run(() -> System.out.println("of type user"));   // valeur visible dans la portée
        ///End ScopedValue (final Java 25, preview Java 21)

        //Structured Concurrency In java 25

//       21. ScopedValue (final Java 25, preview Java 21)
//        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
//            StructuredTaskScope.Subtask<String> user  = scope.fork(() -> findUser());
//            StructuredTaskScope.Subtask<Integer> order = scope.fork(() -> fetchOrder());
//            scope.join().throwIfFailed();        // un échec annule l'autre (ExecutionException)
//            return user.get() + order.get();
//        }
//       22. Structured Concurrency (preview, --enable-preview)

        // Java 21
//        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
//            Subtask<String> user  = scope.fork(() -> findUser());
//            Subtask<Integer> order = scope.fork(() -> fetchOrder());
//            scope.join().throwIfFailed();        // un échec annule l'autre (ExecutionException)
//            return user.get() + order.get();
//        }
        // Java 25+
//        try (var scope = StructuredTaskScope.open()) {
//            Subtask<String> user = scope.fork(() -> findUser());
//            scope.join();                        // FailedException si une sous-tâche échoue
//            return user.get();
//        }

        io.shutdown();
        System.out.println("END PROGRAMME");

    }


    private static int count = 0;
    public synchronized void inc() { count++; } // verrou = this // bloc sur un verrou privé (préféré)

}
