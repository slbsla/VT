## Processus vs Thread : 
Un processus est une instance indépendante d'un programme possédant son propre espace mémoire et ses propres ressources. Un thread est une unité d'exécution à l'intérieur d'un processus. Les threads d'un même processus partagent la mémoire et les ressources, ce qui les rend plus légers mais nécessite des mécanismes de synchronisation pour éviter les problèmes de concurrence.

## Synchronisation (synchronized, sémaphore, atomique, Cyclique barrière) 
 
synchronized sert à protéger une section critique et garantir l'exclusion mutuelle pour des opérations non atomique de type read-modify-write ou check-then-act. Un Semaphore permet de limiter l'accès concurrent à une ressource à N threads. Les classes atomiques comme AtomicInteger offrent des opérations thread-safe non bloquantes basées sur le mécanisme CAS. Enfin, CyclicBarrier permet à plusieurs threads de se synchroniser en attendant que tous atteignent un point donné avant de poursuivre leur exécution. 

## Race condition
 
Une race condition survient lorsque plusieurs threads accèdent simultanément à une donnée partagée et qu'au moins un thread la modifie. Le résultat final dépend alors de l'ordre d'exécution des threads et peut devenir imprévisible. On l'évite généralement avec des mécanismes de synchronisation comme synchronized, Lock ou des structures atomiques telles que AtomicInteger.

## DeadLock 
 
Un deadlock est une situation dans laquelle plusieurs threads se bloquent mutuellement en attendant des ressources détenues les uns par les autres. Cela crée une attente circulaire empêchant toute progression. On l'évite généralement en respectant un ordre unique d'acquisition des verrous, en utilisant des timeouts ou des mécanismes comme tryLock(). Un deadlock bloque l'application, alors qu'une race condition produit surtout des résultats incohérents.

## ThreadPool
 
Un Thread Pool est un ensemble de threads réutilisables géré généralement par un ExecutorService. Son objectif est d'éviter la création excessive de threads, coûteuse en ressources. Les tâches sont placées dans une file d'attente puis exécutées par les threads disponibles du pool. Cela améliore les performances, la stabilité et la scalabilité des applications concurrentes. Dans une application Spring Boot, Tomcat utilise déjà un pool de threads pour traiter les requêtes HTTP. 

## Producer Consumer Pattern 
 
Le pattern Producer/Consumer permet de découpler la production et la consommation de données en utilisant une file d'attente partagée. Les producteurs déposent des messages ou des tâches dans la queue, tandis que les consommateurs les récupèrent et les traitent. En Java, ce modèle est généralement implémenté avec une BlockingQueue, qui gère automatiquement la synchronisation entre threads. Ce pattern est largement utilisé dans les systèmes asynchrones, les thread pools, Kafka et RabbitMQ.
Le pattern Producer/Consumer peut être implémenté sans BlockingQueue en utilisant un objet partagé protégé par synchronized, avec wait() pour suspendre un thread lorsque la condition n'est pas remplie et notifyAll() pour réveiller les threads en attente. Cependant cette solution est plus complexe et plus sujette aux erreurs, raison pour laquelle on privilégie généralement BlockingQueue dans les applications Java modernes.

## Reader Writer Pattern 
 
Le problème Reader/Writer consiste à gérer l'accès concurrent à une ressource partagée en autorisant plusieurs lecteurs simultanés tout en garantissant qu'un seul rédacteur puisse écrire à la fois. En Java, on implémente généralement ce mécanisme avec ReentrantReadWriteLock, qui distingue un verrou de lecture et un verrou d'écriture. Cette approche améliore les performances lorsque les opérations de lecture sont beaucoup plus fréquentes que les écritures.
 

## Daemon & non Daemon

Un thread non-daemon (le cas par défaut, comme le thread main) maintient la JVM en vie : elle ne s'arrête que lorsque tous les threads non-daemon sont terminés. Un thread daemon est un thread de service (garbage collector, tâches de fond) : la JVM s'arrête sans l'attendre, et il est interrompu brutalement, sans exécuter ses blocs finally. On le déclare avec setDaemon(true) avant start(). Un thread hérite du statut daemon du thread qui le crée. Les virtual threads sont toujours daemon.

## Cycle de vie d'un thread

Un thread passe par les états de l'enum Thread.State : NEW (créé, pas encore démarré), RUNNABLE (en cours d'exécution ou prêt à l'être), BLOCKED (en attente d'un moniteur pour entrer dans un bloc synchronized), WAITING (attente sans limite via wait(), join() ou LockSupport.park()), TIMED_WAITING (attente limitée via sleep(), wait(timeout), join(timeout)) et TERMINATED (méthode run() terminée). On appelle start() une seule fois : un second appel lève IllegalThreadStateException. Appeler run() directement exécute le code dans le thread courant, sans créer de nouveau thread.

## Interruption d'un thread

L'interruption est un mécanisme coopératif : interrupt() ne tue pas le thread, il positionne un drapeau. Si le thread est bloqué dans sleep(), wait() ou join(), il reçoit une InterruptedException et le drapeau est remis à false. Sinon, le thread doit vérifier lui-même isInterrupted() dans sa boucle. Bonne pratique : ne jamais avaler une InterruptedException ; soit la propager, soit restaurer le drapeau avec Thread.currentThread().interrupt() pour que le code appelant sache qu'une interruption a été demandée. C'est ce mécanisme qu'utilisent shutdownNow() et Future.cancel(true).

## Starvation (famine) 

La famine survient lorsqu'un thread n'obtient jamais (ou trop rarement) l'accès à une ressource parce que d'autres threads la monopolisent : verrou non équitable toujours récupéré par les mêmes threads, priorité aux lecteurs qui empêche un rédacteur d'écrire, tâches longues qui occupent tout le pool. Contrairement au deadlock, le système progresse, mais pas pour tout le monde. On la limite avec des verrous équitables (new ReentrantLock(true), new Semaphore(n, true)), une priorité aux rédacteurs ou des sections critiques courtes.

## Livelock

Un livelock est une situation où les threads ne sont pas bloqués : ils restent actifs, mais passent leur temps à réagir les uns aux autres sans jamais progresser. Exemple : deux threads qui relâchent leur premier verrou dès qu'un tryLock() échoue, puis réessaient exactement au même rythme. On le corrige en ajoutant un délai aléatoire (backoff) avant de réessayer, ou en imposant un ordre d'acquisition des verrous.

## ReentrantLock

ReentrantLock est un verrou explicite du package java.util.concurrent.locks, équivalent à synchronized mais plus riche : tryLock() avec ou sans timeout, lockInterruptibly(), mode équitable (fair), et plusieurs Condition (await / signal) par verrou, là où synchronized n'offre qu'une seule file wait/notify. Il est réentrant : le thread qui possède le verrou peut le reprendre, un compteur suit le nombre d'acquisitions. Contrepartie : le unlock() doit être fait manuellement, toujours dans un bloc finally. Avec Java 21, il est préféré à synchronized pour les virtual threads, car il ne provoque pas de pinning.

## ExecutorService

ExecutorService est l'interface qui sépare la soumission d'une tâche de son exécution. On soumet des Runnable (execute) ou des Callable (submit, qui renvoie un Future), et le service les exécute sur ses threads. La classe Executors fournit des fabriques : newFixedThreadPool(n), newCachedThreadPool(), newSingleThreadExecutor(), newScheduledThreadPool(n) et, depuis Java 21, newVirtualThreadPerTaskExecutor(). Il faut toujours l'arrêter : shutdown() termine les tâches en cours et refuse les nouvelles, awaitTermination() attend la fin, shutdownNow() interrompt les threads. Depuis Java 19, il est AutoCloseable et s'utilise dans un try-with-resources. En production, on préfère souvent ThreadPoolExecutor configuré à la main, avec une file bornée et une politique de rejet.

## Variables atomiques

Les classes du package java.util.concurrent.atomic (AtomicInteger, AtomicLong, AtomicBoolean, AtomicReference) rendent atomiques des opérations read-modify-write sans verrou, grâce au CAS (compare-and-set) : le thread lit la valeur, calcule la nouvelle, et ne l'écrit que si la valeur n'a pas changé entre-temps ; sinon il recommence. Elles sont non bloquantes et performantes sous contention faible. Sous forte contention, LongAdder est plus rapide qu'AtomicLong pour un compteur, car il répartit les mises à jour sur plusieurs cellules. Limite : une variable atomique protège une seule variable, pas un invariant entre plusieurs variables (il faut alors un verrou ou une AtomicReference vers un objet immuable). Attention aussi au problème ABA avec AtomicReference.

## CompletableFuture

CompletableFuture permet d'écrire des traitements asynchrones non bloquants en chaînant des étapes : supplyAsync() lance une tâche, thenApply() transforme le résultat, thenCompose() enchaîne une autre tâche asynchrone, thenCombine() combine deux résultats, allOf() / anyOf() attendent plusieurs futures, exceptionally() / handle() gèrent les erreurs. Contrairement à Future, il n'oblige pas à bloquer sur get() et peut être complété manuellement (complete()). Par défaut, les tâches async s'exécutent sur le ForkJoinPool.commonPool() : pour des appels bloquants (I/O, base de données), il faut passer un Executor dédié.

## BlockingQueue

BlockingQueue est une file thread-safe dont put() bloque quand la file est pleine et take() bloque quand elle est vide ; offer() et poll() existent aussi avec timeout. C'est la base du pattern Producer/Consumer et des thread pools. Principales implémentations : ArrayBlockingQueue (bornée, tableau, un seul verrou), LinkedBlockingQueue (optionnellement bornée, deux verrous séparés pour put et take), PriorityBlockingQueue (triée, non bornée), SynchronousQueue (capacité zéro, transfert direct) et DelayQueue. Une file bornée est préférable pour appliquer une back-pressure et éviter un OutOfMemoryError.

## ConcurentHashMap

ConcurrentHashMap est une Map thread-safe et performante. Contrairement à Collections.synchronizedMap ou Hashtable, qui verrouillent toute la map, elle permet des lectures sans verrou et ne verrouille que le compartiment (bucket) modifié, avec du CAS pour les insertions dans un compartiment vide. Elle propose des opérations atomiques composées : putIfAbsent(), computeIfAbsent(), compute(), merge(), qui évitent les erreurs de type check-then-act. Ses itérateurs sont faiblement cohérents : ils ne lèvent pas de ConcurrentModificationException mais peuvent ne pas refléter les modifications en cours. Elle refuse les clés et valeurs null, et size() n'est qu'une estimation en présence d'écritures concurrentes.

## Virtual thread

Un virtual thread (final depuis Java 21, projet Loom) est un thread léger géré par la JVM et non par le système d'exploitation. Il ne coûte que quelques centaines d'octets à quelques Ko, contre environ 1 Mo de pile pour un thread plateforme, ce qui permet d'en créer des millions. Son intérêt est le débit des applications à forte charge I/O (appels HTTP, base de données) : on garde un code impératif et bloquant, simple à lire et à déboguer, tout en obtenant la scalabilité de la programmation réactive. Il n'accélère pas le calcul pur (CPU-bound) : il augmente le nombre de tâches simultanées, pas la vitesse de chaque tâche.

## Montage et démontage

Un virtual thread s'exécute en étant monté (mount) sur un thread plateforme appelé carrier : sa pile est alors active sur ce thread. Lorsqu'il effectue une opération bloquante (I/O, sleep, attente sur une BlockingQueue ou un Lock), la JVM le démonte (unmount) : sa pile est copiée dans le tas, et le carrier est libéré pour exécuter un autre virtual thread. Quand l'opération est terminée, le virtual thread est remonté, éventuellement sur un autre carrier, et reprend là où il s'était arrêté. C'est ce mécanisme qui rend le blocage peu coûteux.

## Carrier

Les carriers sont les threads plateforme qui exécutent les virtual threads. Ils appartiennent à un ForkJoinPool dédié, distinct du commonPool, dont la taille par défaut est égale au nombre de cœurs (réglable avec -Djdk.virtualThreadScheduler.parallelism). Un même virtual thread peut changer de carrier au cours de sa vie. Le carrier n'est pas censé être visible du code : Thread.currentThread() renvoie le virtual thread, pas le carrier, mais le toString() d'un virtual thread affiche le carrier sur lequel il est monté.

## API de création

On crée un virtual thread de plusieurs façons : Thread.startVirtualThread(runnable) le crée et le démarre ; Thread.ofVirtual().name("worker-", 0).start(runnable) utilise un builder (unstarted() pour le créer sans le démarrer) ; Thread.ofVirtual().factory() fournit une ThreadFactory ; et Executors.newVirtualThreadPerTaskExecutor() crée un nouveau virtual thread pour chaque tâche soumise, ce qui est la manière la plus courante. isVirtual() permet de savoir si un thread est virtuel. On ne met jamais les virtual threads dans un pool : ils sont jetables, on en crée un par tâche.

## ScopedValue vs ThreadLocal

ThreadLocal donne à chaque thread sa propre copie d'une variable, mais la valeur est modifiable à tout moment, elle vit aussi longtemps que le thread (risque de fuite mémoire dans un pool si on oublie remove()) et InheritableThreadLocal copie les valeurs vers les threads enfants, ce qui coûte cher avec des millions de virtual threads. ScopedValue (final depuis Java 25, preview avant) partage une valeur immuable pendant une portée bien délimitée : ScopedValue.where(KEY, valeur).run(() -> ...). La valeur est lisible avec KEY.get() dans tout le code appelé, disparaît automatiquement à la fin de la portée et est héritée sans copie par les sous-tâches de la Structured Concurrency. On l'utilise pour transmettre un contexte (utilisateur, identifiant de requête, transaction).

## Structured Concurrency

La Structured Concurrency (StructuredTaskScope, encore en preview, à activer avec --enable-preview) traite un groupe de sous-tâches concurrentes comme une seule unité de travail : on ouvre un scope dans un try-with-resources, on lance les sous-tâches avec fork(), puis join() attend leur fin. Si une sous-tâche échoue, les autres sont annulées automatiquement (politique « tout ou rien »), et aucune sous-tâche ne peut survivre à la fin du bloc. Cela évite les fuites de threads et l'annulation manuelle qu'impose un ExecutorService avec des Future, et les thread dumps montrent la hiérarchie parent / enfants. Son API a changé entre les versions preview (ShutdownOnFailure en Java 21, StructuredTaskScope.open() avec des Joiner depuis Java 25).

## Le pinning

Le pinning se produit lorsqu'un virtual thread ne peut pas être démonté de son carrier pendant une opération bloquante : le carrier reste alors bloqué avec lui, ce qui réduit le parallélisme et peut aller jusqu'à bloquer toute l'application si tous les carriers sont épinglés. En Java 21, il survient lors d'un blocage à l'intérieur d'un bloc synchronized et lors d'un appel natif (JNI). Depuis Java 24 (JEP 491), synchronized ne provoque plus de pinning ; seuls restent les appels natifs et quelques cas rares. En Java 21, on le contourne en remplaçant synchronized par ReentrantLock autour des opérations bloquantes, et on le détecte avec -Djdk.tracePinnedThreads=full ou l'événement JFR jdk.VirtualThreadPinned.

## Thread dumps

Un thread dump est une photographie de tous les threads de la JVM avec leur état et leur pile d'appels ; il sert à diagnostiquer un deadlock, une contention ou une application bloquée. On l'obtient avec jstack <pid> ou jcmd <pid> Thread.print, mais ces commandes n'affichent pas les virtual threads. Pour eux, on utilise jcmd <pid> Thread.dump_to_file -format=json <fichier>, qui liste aussi les virtual threads, regroupés par conteneur (executor, scope de Structured Concurrency). Les outils comme VisualVM ou JConsole savent aussi détecter les deadlocks.

## Anti-patterns Virtual thread

Les erreurs classiques avec les virtual threads : les mettre dans un pool (ils sont faits pour être créés à la demande, un par tâche) ; s'en servir pour du calcul CPU-bound, où ils n'apportent rien ; bloquer dans un bloc synchronized sous Java 21, ce qui provoque du pinning ; stocker des objets lourds dans des ThreadLocal, multipliés par des millions de threads ; et compter sur leur nombre pour limiter l'accès à une ressource. Comme on peut en lancer des milliers sans limite, il faut protéger les ressources rares (connexions à la base, API externe) avec un Semaphore plutôt qu'avec la taille d'un pool.

## JDK Flight Recorder (JFR)

JDK Flight Recorder est l'outil de profilage intégré à la JVM, avec un coût très faible, utilisable en production. On le démarre avec -XX:StartFlightRecording=filename=rec.jfr ou jcmd <pid> JFR.start, puis on analyse le fichier avec JDK Mission Control ou la commande jfr print. Pour les virtual threads, il fournit des événements dédiés : jdk.VirtualThreadPinned (blocage avec pinning, activé par défaut au-delà de 20 ms), jdk.VirtualThreadSubmitFailed (échec de démarrage ou de reprise), ainsi que jdk.VirtualThreadStart et jdk.VirtualThreadEnd (désactivés par défaut car très nombreux).