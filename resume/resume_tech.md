# Résumé technique : le code utile

Aide-mémoire très court des API de concurrence Java (Java 21). Les notions sont expliquées dans `resume-thread-shb.md`.

---

## 1. Créer un thread

```java
// 1) extends Thread
class Worker extends Thread {
    @Override public void run() { /* travail */ }
}
new Worker().start();

// 2) implements Runnable (préféré : la classe reste libre d'hériter d'une autre)
class Task implements Runnable {
    @Override public void run() { /* travail */ }
}
new Thread(new Task(), "worker-1").start();

// 3) lambda
Thread t = new Thread(() -> System.out.println("hello"));
t.start();                       // start() crée le thread ; run() s'exécuterait dans le thread courant

// 4) Callable : renvoie un résultat et peut lever une exception (via un ExecutorService)
Callable<Integer> c = () -> 42;
```

## 2. Méthodes utiles de Thread

```java
Thread t = new Thread(task);
t.setName("worker");
t.setDaemon(true);               // avant start() ; la JVM ne l'attend pas
t.setPriority(Thread.MAX_PRIORITY);
t.start();
t.join();                        // attend la fin de t (InterruptedException)
t.join(1000);                    // attend au plus 1 s
Thread.sleep(500);               // InterruptedException
t.interrupt();                   // positionne le drapeau d'interruption
t.isInterrupted();               // lit le drapeau
Thread.interrupted();            // lit ET remet à false (thread courant)
t.getState();                    // NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED
t.isAlive();
Thread.currentThread().getName();

// bonne pratique dans un catch
catch (InterruptedException e) { Thread.currentThread().interrupt(); }
```

## 3. Méthodes de Object : wait / notify / notifyAll

```java
private final Object lock = new Object();
private boolean ready = false;

void await() throws InterruptedException {
    synchronized (lock) {
        while (!ready) lock.wait();  // toujours dans un while (réveils intempestifs)
    }
}

void signal() {
    synchronized (lock) {
        ready = true;
        lock.notifyAll();            // notify() réveille un seul thread
    }
}
// À retenir : wait/notify hors synchronized => IllegalMonitorStateException
```

## 4. synchronized

```java
public synchronized void inc() { count++; }          // verrou = this

public static synchronized void incStatic() { }      // verrou = la classe (X.class)

private final Object lock = new Object();
public void inc2() {
    synchronized (lock) { count++; }                 // bloc sur un verrou privé (préféré)
}
```

## 5. ThreadLocal

```java
private static final ThreadLocal<SimpleDateFormat> FORMAT =
        ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd"));

FORMAT.get();                    // copie propre au thread courant
FORMAT.set(new SimpleDateFormat("dd/MM"));
FORMAT.remove();                 // obligatoire dans un pool (fuite mémoire sinon)
```

## 6. ReentrantLock

```java
private final ReentrantLock lock = new ReentrantLock();      // new ReentrantLock(true) = équitable

lock.lock();
try {
    // section critique
} finally {
    lock.unlock();               // toujours dans finally
}

if (lock.tryLock(1, TimeUnit.SECONDS)) {                   // InterruptedException
    try { /* ... */ } finally { lock.unlock(); }
} else { /* abandon ou nouvel essai */ }

lock.lockInterruptibly();        // attente interruptible

// Condition (équivalent de wait/notify, plusieurs files possibles)
Condition notEmpty = lock.newCondition();
notEmpty.await();                // dans un while, verrou tenu
notEmpty.signal();               // signalAll() pour tous
```

## 7. ReentrantReadWriteLock

```java
private final ReentrantReadWriteLock rw = new ReentrantReadWriteLock();

rw.readLock().lock();            // plusieurs lecteurs en même temps
try { return data; } finally { rw.readLock().unlock(); }

rw.writeLock().lock();           // un seul rédacteur, aucun lecteur
try { data = v; } finally { rw.writeLock().unlock(); }
```

## 8. Semaphore

```java
Semaphore sem = new Semaphore(3);        // 3 permis ; new Semaphore(3, true) = équitable

sem.acquire();                           // bloque s'il n'y a plus de permis (InterruptedException)
try { /* accès limité à 3 threads */ } finally { sem.release(); }

sem.tryAcquire();                        // sans attendre : true / false
sem.tryAcquire(1, TimeUnit.SECONDS);
sem.availablePermits();
```

## 9. CountDownLatch

```java
CountDownLatch latch = new CountDownLatch(3);   // compteur à usage unique

// dans chaque worker
latch.countDown();

// dans le thread qui attend
latch.await();                                  // bloque jusqu'à 0 (InterruptedException)
latch.await(5, TimeUnit.SECONDS);
```

## 10. CyclicBarrier

```java
CyclicBarrier barrier = new CyclicBarrier(3,
        () -> System.out.println("tous arrivés"));  // action lancée une fois par tour

// dans chacun des 3 threads
barrier.await();       // attend les autres ; réutilisable (InterruptedException, BrokenBarrierException)
```

## 11. Exchanger

```java
Exchanger<String> ex = new Exchanger<>();

// thread A
String recu = ex.exchange("de A");   // bloque jusqu'à ce que B appelle exchange
// thread B
String recu = ex.exchange("de B");   // A reçoit "de B", B reçoit "de A"
```

## 12. AtomicInteger / AtomicLong / LongAdder

```java
AtomicInteger n = new AtomicInteger(0);       // AtomicLong : mêmes méthodes
n.get();
n.set(5);
n.incrementAndGet();             // ++n
n.getAndIncrement();             // n++
n.decrementAndGet();
n.addAndGet(10);
n.compareAndSet(5, 6);           // CAS : true si la valeur était 5
n.updateAndGet(x -> x * 2);
n.accumulateAndGet(3, Integer::sum);

LongAdder adder = new LongAdder();            // compteur sous forte contention
adder.increment();
adder.sum();
```

## 13. AtomicReference

```java
record Point(int x, int y) {}                 // objet immuable
AtomicReference<Point> ref = new AtomicReference<>(new Point(0, 0));

ref.get();
ref.set(new Point(1, 1));
Point old = ref.get();
ref.compareAndSet(old, new Point(2, 2));      // compare les références (==)
ref.updateAndGet(p -> new Point(p.x() + 1, p.y()));
```

## 14. ConcurrentHashMap

```java
ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();

map.put("a", 1);
map.get("a");
map.getOrDefault("b", 0);
map.putIfAbsent("a", 2);                           // atomique
map.computeIfAbsent("c", k -> 3);                  // atomique
map.compute("a", (k, v) -> v == null ? 1 : v + 1);
map.merge("mot", 1, Integer::sum);                 // compteur de mots atomique
map.forEach((k, v) -> System.out.println(k + "=" + v));
// null interdit en clé et en valeur
```

## 15. ArrayBlockingQueue (BlockingQueue)

```java
BlockingQueue<String> q = new ArrayBlockingQueue<>(10);   // bornée

q.put("x");                      // bloque si pleine (InterruptedException)
q.take();                        // bloque si vide
q.offer("y");                    // false si pleine, sans attendre
q.offer("y", 1, TimeUnit.SECONDS);
q.poll();                        // null si vide
q.poll(1, TimeUnit.SECONDS);
q.peek();
q.size();
q.remainingCapacity();
// LinkedBlockingQueue : mêmes méthodes, deux verrous (put / take)
```

## 16. Autres collections thread-safe

```java
List<String> l1 = new CopyOnWriteArrayList<>();          // beaucoup de lectures, peu d'écritures
Queue<String> q1 = new ConcurrentLinkedQueue<>();        // non bloquante : offer / poll
List<String> l2 = Collections.synchronizedList(new ArrayList<>());  // un verrou global
synchronized (l2) { for (String s : l2) { } }            // itération à protéger à la main
```

## 17. ExecutorService

```java
ExecutorService pool = Executors.newFixedThreadPool(4);
// newCachedThreadPool(), newSingleThreadExecutor(), newScheduledThreadPool(2)

pool.execute(() -> work());                      // Runnable, pas de résultat
Future<Integer> f = pool.submit(() -> 42);       // Callable, résultat
List<Future<Integer>> all = pool.invokeAll(List.of(() -> 1, () -> 2));

pool.shutdown();                                 // refuse les nouvelles tâches
if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
    pool.shutdownNow();                          // interrompt les threads
}

// Java 19+ : AutoCloseable (close() = shutdown + attente)
try (ExecutorService ex = Executors.newFixedThreadPool(4)) {
    ex.submit(() -> work());
}
```

## 18. Future

```java
Future<Integer> f = pool.submit(() -> 42);

f.get();                         // bloque (InterruptedException, ExecutionException)
f.get(1, TimeUnit.SECONDS);      // TimeoutException
f.isDone();
f.cancel(true);                  // true = interrompt le thread
f.isCancelled();
```

## 19. CompletableFuture

```java
ExecutorService io = Executors.newFixedThreadPool(10);   // sinon ForkJoinPool.commonPool()

CompletableFuture<Integer> cf = CompletableFuture
        .supplyAsync(() -> 21, io)
        .thenApply(x -> x * 2)                            // transforme
        .exceptionally(e -> -1);                          // valeur de secours

cf.thenAccept(System.out::println);                       // consomme
CompletableFuture<Integer> a = CompletableFuture.supplyAsync(() -> 1);
CompletableFuture<Integer> b = CompletableFuture.supplyAsync(() -> 2);
a.thenCombine(b, Integer::sum);                           // deux résultats
a.thenCompose(x -> CompletableFuture.supplyAsync(() -> x + 1)); // enchaîne une tâche async
CompletableFuture.allOf(a, b).join();                     // attend tout
CompletableFuture.runAsync(() -> work());
cf.join();                       // comme get(), sans exception vérifiée
cf.complete(0);                  // compléter à la main
```

## 20. Créer / lancer un virtual thread

```java
Thread vt1 = Thread.startVirtualThread(() -> work());          // crée et démarre

Thread vt2 = Thread.ofVirtual().name("vt-", 0).start(() -> work()); // vt-0, vt-1...
Thread vt3 = Thread.ofVirtual().unstarted(() -> work());       // créé, pas démarré
vt3.start();

ThreadFactory factory = Thread.ofVirtual().factory();

try (ExecutorService ex = Executors.newVirtualThreadPerTaskExecutor()) {  // un VT par tâche
    for (int i = 0; i < 10_000; i++) ex.submit(() -> work());
}                                                              // attend toutes les tâches

Thread.currentThread().isVirtual();
Thread pt = Thread.ofPlatform().name("os").start(() -> work()); // thread plateforme
```

## 21. ScopedValue (final Java 25, preview Java 21)

```java
private static final ScopedValue<String> USER = ScopedValue.newInstance();

ScopedValue.where(USER, "alice").run(() -> service());   // valeur visible dans la portée

void service() {
    USER.get();                  // "alice" ; NoSuchElementException hors portée
    USER.isBound();
}
```

## 22. Structured Concurrency (preview, `--enable-preview`)

```java
// Java 21
try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
    Subtask<String> user  = scope.fork(() -> findUser());
    Subtask<Integer> order = scope.fork(() -> fetchOrder());
    scope.join().throwIfFailed();        // un échec annule l'autre (ExecutionException)
    return user.get() + order.get();
}

// Java 25+
try (var scope = StructuredTaskScope.open()) {
    Subtask<String> user = scope.fork(() -> findUser());
    scope.join();                        // FailedException si une sous-tâche échoue
    return user.get();
}
```
