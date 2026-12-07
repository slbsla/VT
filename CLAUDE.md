# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project purpose

"VT" is a Java learning project on concurrency, aimed at mastering the topics and preparing for technical interviews. The scope is defined in `Objectif.txt` (written in French) and has two parts:

**Multithreading (classic)**
- Thread / process
- Race conditions / deadlocks
- Synchronization: `synchronized`, `Semaphore`, atomics, `CyclicBarrier`
- Thread pools and `ExecutorService`
- Thread-safe collections
- Producer / consumer
- Readers / writers

**Virtual threads**
- Core principles
- Creation APIs
- Structured Concurrency
- `ScopedValue` vs `ThreadLocal`
- Anti-patterns to know
- Monitoring
- Interview concepts

## Repository layout

The folder is a git repository (`origin` = https://github.com/slbsla/VT.git, transferred from `iasamir101/VT`; branch `master`). Main content:

- `simulation/`: Maven project (Java 21; only dependency: Logback, which brings SLF4J) holding the runnable examples, package root `fr.vt.simulation`:
  - `threadclassique`: classic multithreading, one sub-package per notion; learning-order sub-packages are named `etapeN_name`, numbered from 1 (`etape0_race` is the one exception: step 0 of synchronisation, the problem the other steps solve) (`synchroniseurs.{etape0_race (race condition),etape1_semaphore,etape2_synchronized,etape3_countdownlatch,etape4_cyclicbarrier,etape5_exchanger,etape6_mysemaphore}`, `deadlock.{etape1_deadlock,etape2_lockordering,etape3_trylock}` (the problem with detection, then fix by lock ordering, then fix by `tryLock` timeout; bank-transfer theme), `executor.{etape1_pool,etape2_callablefuture,etape3_completablefuture}` (numbered by learning order: pool, then Future, then CompletableFuture), `structuresdonnees.{etape1_atomicinteger,etape2_atomiclong,etape3_atomicreference,etape4_concurrenthashmap,etape5_atomicpair,etape6_concurrentqueue}` (numbered by learning order: atomic CAS counter, `AtomicLong` vs `LongAdder` under contention, CAS on references, thread-safe map, then two hand-written structures, see below), `producteurconsommateur.{etape1_waitnotify,etape2_blockingqueue,etape3_mycustom_queue}`, `lecteurredacteur.{etape1_readwritelock,etape2_stampedlock,etape3_waitnotify,etape4_myreaderwriter}`).
  - Re-implementations of JDK tools (the former `mylib` package no longer exists, at the author's request; do not recreate it). Each class never uses the JDK tool it replaces:
    - `structuresdonnees.etape5_atomicpair`: `MyAtomicPairInteger` (an `AtomicInteger` holding only EVEN numbers, "pair" in French: +2 per increment, odd values rejected; `volatile int` read without lock, writes in `synchronized` methods; the author removed the `VarHandle` version) and its demo, named `Demo`.
    - `structuresdonnees.etape6_concurrentqueue`: `MyConcurrentQueue` (holds `String` only, deliberately not generic: author's choice, do not bring `<T>` back; unbounded, non-blocking API like `ConcurrentLinkedQueue`: `add`, `retrieve` (renamed from `poll` by the author, keep it) returning `null` when empty, `size`; plain `String[]`, initially empty, grown by one slot with `Arrays.copyOf(items, items.length + 1)` (the author chose simplicity over doubling, knowing the O(n) cost), elements shifted on `retrieve()`, under one private lock, no `wait/notify`). Simplified by Claude at the author's request, who chose a plain array over `ArrayDeque` / `ArrayList`: do not bring back the circular array, a Java collection or the blocking version. Its demo is `Main` (name chosen by the author), kept to the basic case at the author's request (2 threads add, then 2 threads retrieve, sizes logged, no automatic checks): do not expand it unless asked; the author had `MyQueueProducerConsumerDemo` removed, so do not recreate it. The bounded blocking queue is `MyBlockingFifo` (`producteurconsommateur.etape3_mycustom_queue`).
    - `producteurconsommateur.etape3_mycustom_queue`: `MyBlockingFifo<T>` (bounded blocking queue: `ArrayDeque` under one private lock, `while` + `wait()`, `notifyAll()`), `MyProducer`, `MyConsumer` and entry point `Main`. **Written by the author**, who wants their class names kept (including `Main`, an exception to the `*Demo` rule). The author chose this simple version to replace the more complex `MyBlockingQueue` (with `close()` and self-checking tests): do not bring that version back or expand this one unless asked.
    - `synchroniseurs.etape6_mysemaphore`: `MySemaphore` (permit counter under a private monitor, `while` + `wait()`, a single `notify()` per `release()`: all waiters wait for the same thing; 0 initial permits allowed, negative rejected; `release()` never blocks) and entry point `Main`. **The author's own version**, which replaced Claude's (`MySemaphoreParkingDemo` was removed): keep their class names (including `Main`, an exception to the `*Demo` rule), and do not bring Claude's version back.
    - `lecteurredacteur.etape3_waitnotify`: `MyReadWriteLock` (`readers`, `writing`, `waitingWriters` under a private monitor; writer priority; `notifyAll()`, also when a waiting writer is interrupted; not reentrant), demo `WaitNotifyReadWriteLockDemo`. Fully written by Claude at the author's request.
    - `lecteurredacteur.etape4_myreaderwriter`: `MyNoteBook` (`readers` + `writeInProgress` under a private `lock` Object; `startReading/endReading/startWriting/endWriting`, the data is a `volatile` field read and written outside the lock; reader priority, no `waitingWriters`), `MyReader`, `MyWriter` and entry point `Main`. **Written by the author**: keep their class names, their English log messages and their code; review it, do not rewrite it or add Javadoc unless asked.
    - The two examples `etape6_mysemaphore` and `lecteurredacteur.etape3_waitnotify` are deliberately short, at the author's request, so they are easy to rewrite in an interview: one-sentence Javadoc (plus "À observer" and "Lancer" on the demo) in `lecteurredacteur.etape3_waitnotify`, no Javadoc in the author's `etape6_mysemaphore`, few comments, demos without automatic checks, no `tryAcquire()` / `availablePermits()`, no `IllegalMonitorStateException` checks. Do not expand them unless asked; the usual Javadoc format below still applies to other new examples.
    - `MyLocker` + `MyCondition` are planned in `simulation/PLAN-mylib.md` (its `mylib` paths are outdated; new location to be decided) but deliberately postponed by the author: do not create them until asked. For these planned classes, **the author writes the method bodies**: provide `TODO` + `throw new UnsupportedOperationException("TODO ...")` with hints and a demo that checks itself and prints `OK` / `ÉCHEC`. Do not fill the bodies in unless asked; review the author's code instead.
  - `virtualthread`: virtual-thread examples (Java 21, no preview). `demo0`: the author's own experiments (`APICreation`, `ComparaisonMemoireEtTempsVT`, `LaverieVirtualThreadsDemo`, `MyTest`), not documented in a README; leave them as they are unless asked. `producteurconsommateur`: `VirtualThreadProducerConsumerDemo` + `Producer` / `Consumer` (blocking `BlockingQueue` code made non-blocking for the OS by virtual threads; carrier shown before / after each wait; part 2 = 10,000 consumers waiting with ~20 OS threads; uses `ReentrantLock`-based queues because `synchronized` pins in Java 21), heavily commented at the author's request.
  - Each example has one entry point named `*Demo` with a `main`. Every class starts with a Javadoc header in French (But / Entrée / Sortie, and for `*Demo` classes an expected-output sample, what to observe, and the `exec:java` command); keep that header format for new examples; helper classes are package-private in the same sub-package, which is why sub-packages can reuse names like `Producer`, `Consumer`, `Reader`.
  - Not covered by an example yet: Structured Concurrency, `ScopedValue` vs `ThreadLocal`, pinning, monitoring.
- French study sheets (notion, flow, pros/cons, tips, best practices, takeaways), one README per topic with a meaningful name; add a section to the matching README when a new example is added:
  - `simulation/README-pools-et-futures.md`: `executor.*` (`FixedThreadPoolDemo`, `CallableFutureDemo`, `CompletableFuture*Demo`).
  - `simulation/README-structures-de-donnees.md`: `structuresdonnees.*` (`AtomicIntegerDemo`, `AtomicLongDemo`, `AtomicReferenceDemo`, `ConcurrentHashMapDemo`, `MyAtomicPairInteger` with `Demo`, `MyConcurrentQueue` with `Main`).
  - `simulation/README-synchroniseurs.md`: `synchroniseurs.*` (`RaceConditionDemo` as step 0, `SemaphoreParkingDemo`, `SynchronizedCounterDemo`, `CountDownLatchDemo`, `CyclicBarrierDemo`, `ExchangerDemo`, `Main` of `etape6_mysemaphore`).
  - `simulation/README-deadlock.md`: `deadlock.*` (`DeadlockDemo`, `LockOrderingDemo`, `TryLockDemo`), plus Coffman conditions and deadlock / livelock / starvation.
  - `simulation/README-producteur-consommateur.md`: `producteurconsommateur.*` (`WaitNotifyProducerConsumerDemo`, `BlockingQueueProducerConsumerDemo`, `Main`).
  - `simulation/README-lecteur-redacteur.md`: `lecteurredacteur.*` (`ReadWriteLockDemo`, `StampedLockDemo`, `WaitNotifyReadWriteLockDemo`, `Main` of `etape4_myreaderwriter`).
  - `simulation/README-virtual-threads.md`: `virtualthread.*` (`VirtualThreadProducerConsumerDemo`; `demo0` is not covered).
  - `simulation/README-thread-classique.md`: global overview of the six READMEs above (deadlock is part 2, right after synchronisation) (learning order, per-topic summary, tool-choice table, interview questions); it treats `RaceConditionDemo` as step 0 of synchronisation. Update it when a README or package changes.
- `knowledge.md`: French refresher course covering every notion of `Objectif.txt`.
- `qcm/qcm.html`: the level-0 quiz (see below).
- `qcm/complet/index.html`: standalone 100-question quiz over every chapter (READMEs + `knowledge.md`), local file only (not published). Questions in the `QUESTIONS` array (`[chapter, text, correct, [3 wrong], explanation]`); question order and answer order are reshuffled on every attempt (author's choice: unpredictable); each answer is checked and explained before moving on; final summary per chapter; progress kept in localStorage. Keep the correct answer from being noticeably the longest option.

Conventions for examples: example files the author hands over belong in `threadclassique` unless stated otherwise. Classes and identifiers in English, comments and console output in French; comment the concurrency mechanism, not trivial code. Output in the whole `simulation` project (`threadclassique` and `virtualthread`, including the short interview versions) goes through SLF4J, never `System.out`: `private static final Logger log = LoggerFactory.getLogger(X.class);` and parameterised messages (`log.info("Voiture {}", id)`), format in `simulation/src/main/resources/logback.xml` (time, thread, level, class, message; it shortens the `exec:java` main thread name to `main`). Output samples in Javadoc and READMEs show only the message, without the log prefix. Never log inside measured loops or race-condition loops.

## Commands

Run from `simulation/`:

```bash
mvn compile                                                      # build
mvn -q compile exec:java -Dexec.mainClass=fr.vt.simulation.threadclassique.synchroniseurs.etape0_race.RaceConditionDemo
```

There is no test suite. Examples are demos verified by running them and reading the console output (expected results are stated in each `*Demo` Javadoc).

## Level-0 quiz

- `qcm/qcm.html`: a 20-question multiple-choice quiz (12 multithreading, 8 virtual threads), published as the Artifact https://claude.ai/artifact/7WMEkMV516Yy1cbTaD6UBN. Questions live in the `QUESTIONS` array (theme, text, correct answer, three wrong ones). Question order and answer order are reshuffled on every attempt, and "Je ne sais pas" is always the last option.
- The page never reveals correct answers; it only shows the final score in %, the duration and the date.
- Each attempt is stored in the Artifact's database, collection `passages` (`date`, `dureeSec`, `pourcentage`, `bonnes`, `total`, `jeNeSaisPas`, `multithreading`, `virtualThreads`). Read it with the `ArtifactData` tool. Opened as a local file, the page falls back to the browser's localStorage.
- To change the quiz, edit `qcm/qcm.html` and republish it to the same URL so the history is kept.

## Conventions

- The author writes in French; keep explanations and comments in French unless asked otherwise.
- Virtual threads, Structured Concurrency and `ScopedValue` need a recent JDK (virtual threads are final from Java 21; Structured Concurrency and `ScopedValue` were preview APIs for several releases), so check the JDK version and whether `--enable-preview` is needed before writing examples that use them.
- Follow the topic order in `Objectif.txt` when adding material, so that each concept builds on the previous one.
