# Virtual threads : fiches de révision

Package racine : `fr.vt.simulation.virtualthread` (sous-packages `demo0`, essais de l'auteur, et `producteurconsommateur`).

Lancer une démo (depuis `simulation/`) :

```bash
mvn -q compile exec:java -Dexec.mainClass=fr.vt.simulation.virtualthread.<package>.<Demo>
```

Chaque fiche suit le même plan : notion, déroulement, avantages, limites, astuces, bonnes pratiques, à retenir.

---

## 1. `VirtualThreadProducerConsumerDemo` : producteur / consommateur avec des virtual threads

### Notion
Oui, le schéma producteur / consommateur fonctionne avec des virtual threads, et c'est même un de leurs cas d'usage typiques. Le point clé tient en une phrase : **on écrit du code bloquant, et la JVM le rend non bloquant pour le système.**

- Un **virtual thread** tourne sur un **thread porteur** (*carrier*), un vrai thread OS d'un `ForkJoinPool` interne (environ un par cœur).
- Quand il attend (`put()` sur une file pleine, `take()` sur une file vide, `sleep()`, I/O…), la JVM le **détache** (*unmount*) : sa pile est copiée dans le tas, et le porteur part exécuter un autre virtual thread.
- Quand l'attente se termine, il est **remonté** (*mount*) sur un porteur libre, pas forcément le même.

| | Thread classique | Virtual thread |
|---|---|---|
| `take()` sur une file vide | bloque un thread OS (~1 Mo de pile) | bloque seulement le virtual thread ; le porteur est libéré |
| 10 000 consommateurs en attente | 10 000 threads OS | ~20 threads OS |
| Code à écrire | `put()` / `take()` | **le même** `put()` / `take()` |

« Non bloquant » ne veut donc **pas** dire qu'il faut une file non bloquante (`offer()` / `poll()` en boucle) : ce serait une attente active qui brûle un porteur. On garde une `BlockingQueue`.

### Les classes du package

| Classe | Rôle |
|---|---|
| `VirtualThreadProducerConsumerDemo` | Point d'entrée, en deux parties (voir plus bas). Contient aussi `porteur()`, qui lit le porteur courant dans le `toString()` du virtual thread. |
| `Producer` | Dépose ses articles avec `put()` et logue le porteur avant et après. |
| `Consumer` | Retire avec `take()`, traite en 100 ms, s'arrête sur la poison pill. |

### Déroulement
**Partie 1 : la chaîne classique.** 2 producteurs × 5 articles, 2 consommateurs, une `ArrayBlockingQueue` de 3 places.
1. Les virtual threads sont nommés par des fabriques `Thread.ofVirtual().name("producteur-", 1).factory()`, et lancés par `Executors.newThreadPerTaskExecutor(fabrique)` : un nouveau virtual thread par tâche, jamais de pool.
2. Les consommateurs sont plus lents que les producteurs : la file se remplit, et les producteurs attendent dans `put()` (contre-pression).
3. Le `try`-with-resources des producteurs attend leur fin ; `main` dépose alors **une poison pill par consommateur**.
4. Le `try`-with-resources des consommateurs attend leur fin, puis `Articles consommés : 10 (attendu : 10)`.

**Partie 2 : le passage à l'échelle.** 10 000 consommateurs attendent en même temps sur `take()` d'une file vide. `main` attend 1 s, logue le nombre de threads OS (`ThreadMXBean.getThreadCount()`, qui ne compte pas les virtual threads), puis dépose 10 000 articles.

Extrait de sortie :

```
dépose 204 | porteur avant put : ForkJoinPool-1-worker-1 | après : ForkJoinPool-1-worker-3
traite 202 | porteur avant take : ForkJoinPool-1-worker-6 | après take + traitement : ForkJoinPool-1-worker-7
consommateur-1 reçoit la poison pill : il s'arrête
Articles consommés : 10 (attendu : 10)
10000 consommateurs bloqués sur take() | threads OS vivants dans la JVM : 27
Articles consommés : 10000 (attendu : 10000) en 1283 ms
```

À observer :
- Un porteur « après » **différent** du porteur « avant » : le virtual thread a été détaché pendant l'attente, puis remonté ailleurs.
- 10 000 attentes simultanées pour **une vingtaine de threads OS**.

### Avantages
- **Même code** que la version classique (`BlockingQueue`, `put()`, `take()`), lisible et facile à déboguer, contrairement au code réactif ou aux callbacks.
- Attendre ne coûte presque rien : on peut avoir un virtual thread par client, par requête, par message.
- Contre-pression gratuite avec une file bornée.

### Limites
- **Pinning en Java 21** : un virtual thread qui attend **dans un bloc `synchronized`** (ou sur `Object.wait()`) reste collé à son porteur. Une file maison en `synchronized` + `wait()` (comme `MyBlockingFifo`) perd donc l'avantage. `ArrayBlockingQueue` et `LinkedBlockingQueue` utilisent un `ReentrantLock` et n'ont pas ce problème. Corrigé en Java 24 (JEP 491).
- Aucun gain pour du travail **CPU** pur : il n'y a pas plus de porteurs que de cœurs.
- La file reste la ressource partagée : 10 000 consommateurs sur une seule file, c'est de la contention sur son verrou.

### Astuces
- `-Djdk.tracePinnedThreads=full` (Java 21 à 23) affiche une pile à chaque pinning.
- Le nom d'un virtual thread est vide par défaut : nommer via `Thread.ofVirtual().name(...)` pour des logs lisibles.
- Le `toString()` d'un virtual thread montre son porteur courant (`…@ForkJoinPool-1-worker-3`).

### Bonnes pratiques
- Garder `put()` / `take()` (bloquants) ; ne pas faire de boucle active avec `offer()` / `poll()`.
- Une file **bornée** entre producteurs et consommateurs, pour la contre-pression.
- Ne **jamais** mettre les virtual threads dans un pool : un nouveau par tâche (`newVirtualThreadPerTaskExecutor()` ou `newThreadPerTaskExecutor(fabrique)`).
- Une poison pill **par consommateur**, déposée avec `put()` une fois **tous** les producteurs terminés.
- En Java 21, préférer `ReentrantLock` à `synchronized` autour d'une attente.

### À retenir
> Avec les virtual threads, on écrit du code **bloquant** (`put()` / `take()`), et c'est la JVM qui le rend **non bloquant** : un virtual thread qui attend libère son thread OS. Attention au **pinning** en Java 21 : pas d'attente dans un `synchronized`.

## Questions d'entretien fréquentes

1. **Peut-on faire un producteur / consommateur avec des virtual threads ?** Oui, avec la même `BlockingQueue` : `put()` et `take()` détachent le virtual thread de son porteur pendant l'attente.
2. **Faut-il une file non bloquante pour être « non bloquant » ?** Non. Une boucle `poll()` est une attente active qui occupe un porteur. Le code bloquant sur virtual thread est déjà non bloquant pour l'OS.
3. **Qu'est-ce que le pinning ?** Un virtual thread qui ne peut pas se détacher de son porteur pendant une attente : en Java 21, dans un `synchronized` ou sur `Object.wait()`. Corrigé en Java 24 (JEP 491).
4. **Pourquoi ne pas mettre les virtual threads dans un pool ?** Ils coûtent quelques centaines d'octets : on en crée un par tâche. Pour limiter un accès concurrent (base de données…), on utilise un `Semaphore`, pas la taille d'un pool.
