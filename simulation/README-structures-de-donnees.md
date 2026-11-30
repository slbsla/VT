# Structures de données thread-safe : fiches de révision

Package racine : `fr.vt.simulation.threadclassique.structuresdonnees` (les packages `etape1_atomicinteger` à `etape6_concurrentqueue` ci-dessous en sont des sous-packages).

Fil conducteur : **comment modifier une donnée partagée sans perdre d'écriture**. Les trois premières étapes le font avec le **CAS** (Compare-And-Swap) sur une variable ; la quatrième passe à une map entière. Les étapes 5 et 6 **réécrivent** deux structures à la main, avec `synchronized` : un entier atomique et une file bloquante.

| Étape | Package | Démo | Notion |
|---|---|---|---|
| 1 | `etape1_atomicinteger` | `AtomicIntegerDemo` | `AtomicInteger`, CAS sur un entier |
| 2 | `etape2_atomiclong` | `AtomicLongDemo` | `AtomicLong` vs `LongAdder` sous forte contention |
| 3 | `etape3_atomicreference` | `AtomicReferenceDemo` | `AtomicReference`, CAS sur un objet |
| 4 | `etape4_concurrenthashmap` | `ConcurrentHashMapDemo` | `HashMap` vs `ConcurrentHashMap` |
| 5 | `etape5_atomicpair` | `Demo` | `MyAtomicPairInteger` : entier atomique maison, toujours **pair** |
| 6 | `etape6_concurrentqueue` | aucune | `MyConcurrentQueue<T>` : file bloquante bornée maison |

Les étapes sont numérotées dans l'ordre d'apprentissage conseillé :

| Ordre | Notion | Pourquoi à cette place |
|---|---|---|
| 1 | `AtomicInteger` | C'est le plus simple, et il rejoint la démo de race condition déjà écrite (`RaceConditionDemo`) : on corrige `counter++` sans `synchronized`. |
| 2 | `AtomicLong` / `LongAdder` | Même compteur en 64 bits, mais sous **forte contention** : on voit la limite du CAS (les réessais) et comment `LongAdder` la contourne. |
| 3 | `AtomicReference` | Il généralise le CAS à n'importe quel objet (`compareAndSet` dans une boucle de réessai). |
| 4 | `ConcurrentHashMap` | Son atomicité (`merge`, `compute`, `putIfAbsent`) devient plus facile à comprendre une fois le CAS vu. |
| 5 | `MyAtomicPairInteger` | Après avoir utilisé les atomiques du JDK, on en écrit un soi-même, avec un invariant à protéger. |
| 6 | `MyConcurrentQueue` | On passe d'une seule variable à un état complet (tableau, indices, compteur), avec attente et réveil des threads. |

Lancer une démo (depuis `simulation/`) :

```bash
mvn -q compile exec:java -Dexec.mainClass=fr.vt.simulation.threadclassique.structuresdonnees.<package>.<Demo>
```

Chaque fiche suit le même plan : notion, déroulement, avantages, limites, astuces, bonnes pratiques, à retenir.

---

## 1. `AtomicIntegerDemo` : un compteur sans verrou

### Notion
Un `AtomicInteger` est un entier dont les opérations (`incrementAndGet`, `addAndGet`, `compareAndSet`…) sont **atomiques** : elles ne peuvent pas être entrecoupées par un autre thread. Il s'appuie sur une instruction du processeur, le **Compare-And-Swap (CAS)** : « écrire la nouvelle valeur seulement si la valeur actuelle est celle que j'ai lue, sinon recommencer ».

### Déroulement
1. Deux threads font chacun **100 000** incréments sur deux compteurs partagés : un `int` ordinaire et un `AtomicInteger`.
2. Sur l'`int`, `counter++` fait trois étapes (lire, ajouter, écrire) : les threads se marchent dessus et des incréments sont perdus.
3. Sur l'`AtomicInteger`, `incrementAndGet()` est indivisible : aucun incrément perdu.
4. Après les `join()`, `main` compare : attendu `200000`, `int` environ **169 725** (change à chaque exécution), `AtomicInteger` toujours **200 000**.

### Avantages
- Pas de verrou : aucun thread n'est mis en attente ni endormi, donc pas de risque de **deadlock** avec une seule variable.
- Plus léger qu'un `synchronized` quand la contention est faible ou modérée.
- API riche : `getAndIncrement`, `addAndGet`, `updateAndGet(fn)`, `accumulateAndGet(x, fn)`.

### Limites
- **Une seule variable** : deux `AtomicInteger` ne se modifient pas ensemble de façon atomique. Pour garder un invariant sur plusieurs valeurs, il faut un verrou ou un objet immuable dans un `AtomicReference`.
- Sous forte contention, les réessais du CAS s'accumulent (les threads « tournent » pour rien).
- Atomique ne veut pas dire « cohérent » : `if (c.get() < 10) c.incrementAndGet()` reste un check-then-act (deux appels). Il faut `updateAndGet` ou `compareAndSet`.

### Astuces
- `incrementAndGet()` renvoie la valeur **après**, `getAndIncrement()` la valeur **avant**.
- `compareAndSet(attendu, nouveau)` renvoie `true` si le swap a eu lieu : base de tout algorithme sans verrou.
- Pour un compteur très disputé (statistiques, métriques), `LongAdder` est plus rapide qu'`AtomicLong` : voir l'étape 2.
- Variantes : `AtomicLong` (64 bits, étape 2), `AtomicBoolean`.

### Bonnes pratiques
- Compteur ou indicateur simple partagé : préférer un atomique à `synchronized`.
- Utiliser `updateAndGet` / `accumulateAndGet` plutôt que `get()` puis `set()` : l'opération reste atomique.
- Ne pas mélanger accès atomiques et accès ordinaires à la même donnée.

### À retenir
> `AtomicInteger` = un compteur **atomique sans verrou**, basé sur le **CAS**. Parfait pour **une** variable ; ne protège pas un invariant sur plusieurs variables.

---

## 2. `AtomicLongDemo` : `AtomicLong` vs `LongAdder`

### Notion
`AtomicLong` est l'équivalent 64 bits d'`AtomicInteger` : même API, même CAS sur **une seule case mémoire**. Quand beaucoup de threads incrémentent cette case en même temps, la plupart des CAS échouent et recommencent : le compteur devient un goulot d'étranglement. `LongAdder` (Java 8) contourne le problème : il garde une **base** et un tableau de **cellules**. Un thread qui entre en conflit sur la base écrit dans une cellule à lui ; `sum()` additionne la base et toutes les cellules.

### Déroulement
1. 8 threads font chacun **2 000 000** d'incréments sur un `AtomicLong` partagé (`incrementAndGet()`), et on mesure la durée.
2. Les mêmes 8 threads refont la même chose sur un `LongAdder` partagé (`increment()`).
3. Après les `join()`, `main` affiche les deux totaux (`get()` et `sum()`) et les deux durées.
4. L'ensemble est répété 3 fois.
5. Résultat : les deux totaux valent toujours **16 000 000**, mais `AtomicLong` met environ **200 à 300 ms** et `LongAdder` environ **20 à 30 ms**.

### Pourquoi 8 threads et 2 000 000 d'incréments
L'écart n'apparaît qu'avec une **forte contention** : beaucoup de threads qui écrivent sans arrêt dans le même compteur. Avec 2 threads et peu d'incréments, `AtomicLong` est aussi rapide, voire plus.

### Avantages
- `LongAdder` **passe à l'échelle** : plus il y a de threads, plus l'écart avec `AtomicLong` grandit.
- Les deux restent **sans verrou** et ne perdent aucun incrément.
- `AtomicLong` donne une valeur **exacte à tout instant** et offre `compareAndSet`, `updateAndGet`, `getAndIncrement`.

### Limites
- `LongAdder.sum()` n'est **pas une photo atomique** : si des threads écrivent pendant l'appel, le résultat peut ne pas correspondre à un instant précis. Il est exact une fois les écritures terminées.
- `LongAdder` n'a **ni `compareAndSet` ni `incrementAndGet`** : impossible d'obtenir « la valeur juste après mon incrément ». Il ne convient donc pas pour générer des identifiants uniques.
- `LongAdder` occupe **plus de mémoire** (une cellule par thread en conflit).
- Une mesure de durée dans un `main` reste approximative (compilation JIT, charge de la machine) : seul l'**écart** entre les deux compteurs est significatif. Pour un vrai benchmark, on utilise JMH.

### Astuces
- `LongAccumulator` généralise `LongAdder` à n'importe quelle opération associative : `new LongAccumulator(Long::max, Long.MIN_VALUE)` garde un maximum.
- Dans une `ConcurrentHashMap` de compteurs : `map.computeIfAbsent(clé, k -> new LongAdder()).increment()`.
- `sumThenReset()` lit et remet à zéro, pratique pour des métriques par période (imprécis si des threads écrivent en même temps).

### Bonnes pratiques
- **Compteur de statistiques** (requêtes, erreurs, octets), souvent écrit et rarement lu : `LongAdder`.
- **Séquence d'identifiants**, seuil à tester ou besoin de `compareAndSet` : `AtomicLong`.
- Choisir sur une mesure, pas par réflexe : à faible contention, `AtomicLong` suffit.

### À retenir
> `AtomicLong` = **une** case, CAS exact à tout instant, mais ralenti par les réessais sous forte contention. `LongAdder` = **plusieurs** cellules additionnées par `sum()` : beaucoup plus rapide pour **compter**, mais pas de `compareAndSet` ni de valeur instantanée exacte.

---

## 3. `AtomicReferenceDemo` : le CAS sur un objet

### Notion
`AtomicReference<V>` applique le CAS à une **référence** : `compareAndSet(attendu, nouveau)` remplace la référence **seulement si elle est toujours celle qu'on a lue**. Combiné à des objets qu'on ne modifie jamais (on en fabrique une copie), il permet des structures sans verrou.

### Déroulement
**Partie 1 : une écriture ordinaire (le problème).**
1. Deux threads écrivent chacun une valeur (`"B"` et `"C"`) dans la **même variable** `String`, sans protection.
2. Il n'y a **pas de vérification** : la dernière écriture l'emporte. Le programme affiche `B` ou `C` selon l'ordre imprévisible des threads (race condition).

**Partie 2 : `compareAndSet` (la solution).**
1. Un `AtomicReference<String>` vaut `"EN_ATTENTE"`. Deux threads tentent chacun de le changer : le thread 1 vers `"VALIDE"`, le thread 2 vers `"REFUSE"`.
2. Chaque thread appelle `compareAndSet("EN_ATTENTE", nouvelleValeur)` : « change le statut **seulement s'il vaut toujours** `EN_ATTENTE` ».
3. Le premier thread qui passe réussit (`true`) et le statut change. L'autre trouve que le statut n'est plus `EN_ATTENTE` : son `compareAndSet` renvoie `false` et **ne change rien**.
4. Le statut final est `VALIDE` ou `REFUSE` : jamais un mélange, et **un seul thread a gagné**.

### Avantages
- Mise à jour atomique d'un **objet entier** (pas seulement un nombre), sans verrou.
- Aucun thread bloqué : en cas d'échec, il réessaie.
- Fonctionne bien avec des objets **immuables** : on publie une version complète et cohérente d'un coup.

### Limites
- **Compare par référence (`==`), pas avec `equals()`** : deux objets égaux mais distincts ne sont pas reconnus.
- **Problème ABA** : la valeur passe de A à B puis revient à A entre la lecture et le CAS ; le CAS réussit sans voir le changement. `AtomicStampedReference` (valeur + numéro de version) le résout.
- Copier tout l'objet à chaque modification coûte cher.
- Sous forte contention, beaucoup de réessais perdus.

### Astuces
- `updateAndGet(fn)` et `accumulateAndGet` font la boucle CAS à votre place : `list.updateAndGet(l -> ajouter(l, x))`. La fonction peut être appelée plusieurs fois : elle doit être **sans effet de bord**.
- `getAndSet(valeur)` : échange atomique (renvoie l'ancienne référence).
- `compareAndSet(null, x)` est la façon sans verrou de faire une **initialisation unique** ou de désigner un « propriétaire ».

### Bonnes pratiques
- Publier des objets **immuables** (ou jamais modifiés après publication) dans l'`AtomicReference`.
- La fonction de calcul doit être courte, pure et rejouable.
- La démo montre le `compareAndSet` seul ; la **boucle de réessai** (lire, calculer une nouvelle version, `compareAndSet`, recommencer si `false`) est le schéma décrit ci-dessus mais n'est pas codée dans la démo.
- En vrai code, préférer une structure prête à l'emploi (`CopyOnWriteArrayList`, `ConcurrentLinkedQueue`) à une boucle CAS écrite à la main.

### À retenir
> `AtomicReference` = **CAS sur un objet** : lire, calculer une nouvelle version, `compareAndSet`, **recommencer en cas d'échec**. Compare par **référence** ; attention au problème **ABA**.

---

## 4. `ConcurrentHashMapDemo` : une map partagée entre threads

### Notion
`HashMap` n'est **pas thread-safe**. Deux threads qui écrivent en même temps corrompent sa structure interne. `ConcurrentHashMap` est conçue pour des accès concurrents.

### Déroulement
1. Deux threads insèrent chacun 100 000 clés **différentes** (0 à 99 999 pour l'un, 100 000 à 199 999 pour l'autre).
2. On attend les deux avec `join()`, puis on lit `map.size()`.
3. Résultat sur la `HashMap` : **moins de 200 000** clés, et la valeur change à chaque exécution (exemple : 160 091). Parfois une exception.
4. Résultat sur la `ConcurrentHashMap` : toujours **200 000**.

### Pourquoi la `HashMap` perd des données alors que les clés sont distinctes
Les threads n'écrivent pas la même clé, mais ils partagent la **structure interne** (tableau de cases, chaînage, redimensionnement). Deux `put()` simultanés peuvent :
- viser la même case, et l'un écrase le chaînage de l'autre ;
- tomber pendant un **redimensionnement** : des entrées sont recopiées dans l'ancien tableau et disparaissent.

`ConcurrentHashMap` verrouille **par case** (et gère le redimensionnement à plusieurs threads) : aucune insertion perdue.

### Avantages
- Lectures sans verrou, écritures sur des cases différentes en parallèle : bien plus scalable qu'une map entièrement verrouillée.
- Opérations atomiques prêtes à l'emploi : `putIfAbsent`, `computeIfAbsent`, `compute`, `merge`.
- Les itérateurs ne lèvent pas `ConcurrentModificationException` (ils sont « faiblement cohérents »).

### Limites
- **Chaque appel est atomique, pas un enchaînement d'appels.** `get()` puis `put()` reste une race condition (check-then-act) : deux threads peuvent lire la même valeur et l'un écrase l'autre. Avec un compteur, on perd des incréments. La solution est `map.merge(clé, 1, Integer::sum)`, atomique. *(La démo actuelle ne montre que l'insertion de clés distinctes, pas ce cas.)*
- Pas de clé ni de valeur `null` (`NullPointerException`).
- `size()` et les itérations sont des **instantanés approximatifs** si la map change en même temps.
- Pas de verrou exposé pour verrouiller plusieurs opérations ensemble.

### Astuces
- Pour compter : `merge(clé, 1, Integer::sum)`. Pour un compteur très disputé, `LongAdder` en valeur : `map.computeIfAbsent(k, x -> new LongAdder()).increment()`.
- Pour initialiser paresseusement : `computeIfAbsent(clé, k -> créer())`.
- Pourquoi la démo marche : beaucoup d'opérations (100 000 par thread) et **aucun affichage** (`println` ou log) dans la boucle. Avec peu d'opérations, un thread finit avant que l'autre démarre. Un affichage utilise un verrou et ralentit tellement les threads qu'ils ne se chevauchent presque plus.
- Une démo sans perte de données ne prouve pas que le code est correct : une race condition est probabiliste.

### Bonnes pratiques
- Toute map partagée entre threads en écriture : `ConcurrentHashMap`, pas `HashMap`.
- Jamais de `if (!map.containsKey(k)) map.put(k, v)` : utiliser `putIfAbsent` ou `computeIfAbsent`.
- Garder les fonctions passées à `compute*` / `merge` **courtes**, sans effet de bord et sans appel à la même map : elles s'exécutent sous verrou.
- `Collections.synchronizedMap` fonctionne, mais un seul verrou pour toute la map : moins performant.

### À retenir
> `HashMap` + threads = données perdues même avec des clés distinctes. `ConcurrentHashMap` protège **chaque appel**, pas la séquence d'appels : utiliser `merge` / `compute` / `putIfAbsent`.

---

## 5. `MyAtomicPairInteger` : un entier atomique maison, toujours pair

### Notion
Un `AtomicInteger` maison qui ne contient que des nombres **pairs** : 0, 2, 4… Un incrément ajoute 2, et une valeur impaire est refusée (`IllegalArgumentException`). L'invariant « toujours pair » doit être vrai **à chaque lecture**, pas seulement à la fin.

API : `get()`, `compareAndSet(attendu, nouveau)`, `incrementAndGet()` et `addAndGet(delta)`.

Le champ est un `volatile int value` :
- les **écritures** (`compareAndSet`, `addAndGet`) sont `synchronized` : « lire, calculer, écrire » se fait d'un bloc, un seul thread à la fois. `incrementAndGet()` appelle `addAndGet(2)` ;
- la **lecture** `get()` se fait sans verrou : grâce à `volatile`, elle voit la dernière valeur écrite, toujours paire car écrite en une seule fois.

```java
public synchronized int addAndGet(int delta) { requireEven(delta); value += delta; return value; }
public synchronized boolean compareAndSet(int expected, int newValue) {
    requireEven(newValue);
    if (value != expected) return false;   // comparer à la valeur COURANTE
    value = newValue; return true;
}
```

### Déroulement
1. Dans `Demo`, deux threads ajoutent chacun **100 000 fois 2** à deux compteurs partagés : un `int` ordinaire et un `MyAtomicPairInteger`.
2. Sur l'`int`, `counter = counter + 2` n'est pas atomique : des ajouts peuvent être perdus.
3. Après les `join()`, `main` affiche les résultats : attendu `400000`, `int` souvent inférieur (par exemple **399 892**, variable), `MyAtomicPairInteger` toujours **400 000** (affiché sur la ligne « AtomicInteger »).

La démo vérifie qu'aucun ajout n'est perdu. Elle ne teste ni la parité pendant les écritures, ni le refus des valeurs impaires, ni `compareAndSet`.

### Avantages
- Simple à écrire et à relire : un seul verrou pour toutes les écritures.
- Lectures sans verrou.
- L'invariant est protégé dans la classe : le code extérieur ne peut pas y mettre une valeur impaire.

### Limites
- Les écritures sont **bloquantes**. `AtomicInteger` utilise une opération atomique ou une boucle CAS, sans verrou (`VarHandle` ou `Unsafe`) : `while (true) { c = value; if (CAS(c, c + 2)) return c + 2; }`.
- Le verrou est `this` : un code extérieur qui le prend bloque les écritures.

### Astuces
- `value += 2` sur un `volatile` n'est **pas** atomique : `volatile` donne la visibilité, pas l'atomicité.
- `v % 2` vaut `-1` pour un impair négatif : tester `!= 0`, pas `== 1`.
- `compareAndSet` compare `expected` à la valeur **courante**, pas à `newValue`.

### Bonnes pratiques
- Faire le test et l'écriture **sous le même verrou**.
- Vérifier la parité **avant** d'écrire : `compareAndSet(0, 5)` doit échouer sans rien modifier.
- Ne pas remplacer un ajout de 2 par deux ajouts atomiques de 1 : un lecteur pourrait voir une valeur impaire entre les deux.

### À retenir
> Un invariant se protège en passant d'une valeur valide à une autre **en une seule opération atomique**. Écritures sous verrou et lecture `volatile` sans verrou : cela suffit si chaque écriture laisse un état valide.

---

## 6. `MyConcurrentQueue` : une file bloquante maison

### Notion
Une file bloquante **bornée**, comme `ArrayBlockingQueue` : `put()` attend tant que la file est pleine, `take()` attend tant qu'elle est vide. C'est la **contre-pression** : un producteur trop rapide est freiné au lieu de remplir la mémoire. C'est la question d'entretien « code-moi une `BlockingQueue` ».

API : `MyConcurrentQueue(int capacity)`, `put(T)`, `T take()`, `int size()` et `int capacity()`. `null` est refusé, comme dans toute `BlockingQueue`.

Cette étape contient **seulement la classe**, sans démo. Pour voir une file maison avec des producteurs et des consommateurs, lancer `CustomQueueProducerConsumerDemo` (`producteurconsommateur.etape3_mycustom_queue`). Cette démo utilise une **autre** classe, `MyBlockingQueue` : elle ne teste donc pas `MyConcurrentQueue`.

### Déroulement
Les éléments sont dans un **tableau circulaire** : `head` = prochain élément à lire, `tail` = prochaine case libre, `count` = nombre d'éléments. Après la dernière case, on repart à 0 (`(i + 1) % capacité`). Tout cet état est protégé par **un seul moniteur**, un objet `lock` privé.

```java
public void put(T e) throws InterruptedException {
    synchronized (lock) {
        while (count == items.length) lock.wait();      // pleine : on attend
        items[tail] = e; tail = (tail + 1) % items.length; count++;
        lock.notifyAll();                               // réveiller les consommateurs
    }
}
public T take() throws InterruptedException {
    synchronized (lock) {
        while (count == 0) lock.wait();                 // vide : on attend
        T e = (T) items[head]; items[head] = null; head = (head + 1) % items.length; count--;
        lock.notifyAll();                               // réveiller les producteurs
        return e;
    }
}
```

### Avantages
- Ordre FIFO et contre-pression, avec seulement `synchronized` et `wait/notifyAll`.
- Tableau alloué une seule fois : pas de nœud à créer pour chaque élément.
- Le verrou privé empêche un code extérieur de bloquer la file ou de perturber ses notifications.

### Limites
- **Réveils inutiles** : producteurs et consommateurs attendent sur le même moniteur. `ArrayBlockingQueue` utilise un `ReentrantLock` et deux `Condition` (`notFull`, `notEmpty`) pour ne réveiller que le bon camp avec `signal()`.
- Pas de timeout ni de `close()` (pour `close()`, voir `MyBlockingQueue`).
- `size()` peut être dépassée dès le retour : `if (size() < capacité) put(e)` ne garantit pas que `put()` n'attendra pas (check-then-act).

### Astuces
- **`while` et pas `if`** : au réveil, un autre thread a pu prendre la place ou l'élément, et le réveil peut être intempestif (*spurious wakeup*).
- **`notifyAll()` et pas `notify()`** : `notify()` pourrait réveiller le mauvais camp. Le signal serait perdu et tous les threads pourraient finir par attendre.
- `wait()` et `notifyAll()` s'appellent **sur l'objet verrouillé**, sinon `IllegalMonitorStateException`.

### Bonnes pratiques
- Mettre la case libérée à `null` dans `take()` : sinon, le tableau garde une référence qui empêche le ramasse-miettes de libérer l'objet.
- Pour l'arrêt, envoyer une poison pill **par consommateur**, une fois **tous** les producteurs terminés.
- En production, utiliser `ArrayBlockingQueue`.

### À retenir
> File bloquante = état partagé sous **un** verrou, attente avec **`while (condition d'attente) wait()`**, réveil avec **`notifyAll()`** après chaque changement. Version JDK : un `ReentrantLock` et deux `Condition`.

---

## Comparatif : choisir la bonne structure

| Besoin | Outil |
|---|---|
| Compteur ou indicateur simple partagé | `AtomicInteger` / `AtomicLong` / `AtomicBoolean` |
| Compteur très disputé (métriques) | `LongAdder` (`AtomicLong` si besoin de `compareAndSet` ou d'une valeur exacte à tout instant) |
| Remplacer atomiquement un objet entier | `AtomicReference` (objet immuable) |
| Initialiser une valeur une seule fois, sans verrou | `compareAndSet(null, valeur)` |
| Map partagée entre threads | `ConcurrentHashMap` |
| Mettre à jour atomiquement une entrée de map | `merge` / `compute` / `computeIfAbsent` / `putIfAbsent` |
| Protéger un invariant sur plusieurs variables | `synchronized` ou un verrou (voir `synchroniseurs`) |
| Passer des éléments entre threads, avec contre-pression | `ArrayBlockingQueue` (`MyConcurrentQueue` pour comprendre son principe) |

## Questions d'entretien fréquentes

1. **Qu'est-ce que le CAS ?** Une instruction atomique du processeur : écrire la nouvelle valeur seulement si la valeur actuelle est celle attendue, sinon échouer (et réessayer).
2. **Pourquoi `counter++` n'est-il pas thread-safe ?** Trois étapes (lire, ajouter, écrire) : deux threads peuvent lire la même valeur et perdre un incrément.
3. **`AtomicInteger` ou `synchronized` pour un compteur ?** `AtomicInteger` : sans verrou, plus léger. `synchronized` si plusieurs variables doivent rester cohérentes entre elles.
4. **Qu'est-ce que le problème ABA ?** La valeur passe de A à B puis revient à A : le CAS ne voit pas le changement. Solution : `AtomicStampedReference`.
5. **`compareAndSet` compare-t-il avec `equals()` ?** Non, par **référence** (`==`).
6. **`ConcurrentHashMap` est thread-safe : `get` puis `put` est-il sûr ?** Non (check-then-act) : utiliser `merge`, `compute` ou `putIfAbsent`.
7. **Pourquoi `HashMap` perd des données avec des clés différentes ?** Structure interne partagée et redimensionnement concurrent.
8. **`ConcurrentHashMap` ou `Collections.synchronizedMap` ?** `ConcurrentHashMap` : verrouillage par case et lectures sans verrou, bien plus scalable qu'un verrou unique sur toute la map.
9. **`AtomicLong` ou `LongAdder` ?** `LongAdder` pour un compteur très disputé et rarement lu (métriques) : il répartit les écritures sur plusieurs cellules et évite les réessais du CAS. `AtomicLong` quand il faut `compareAndSet`, `incrementAndGet` (identifiants) ou une valeur exacte à tout instant. (`AtomicLongDemo`)
10. **Pourquoi un `AtomicLong` ralentit-il avec beaucoup de threads ?** Tous font leur CAS sur la même case mémoire : un seul réussit à chaque tour, les autres relisent et recommencent, et la ligne de cache fait sans cesse l'aller-retour entre les cœurs.
11. **Pourquoi `volatile int` + `value += 2` ne suffit-il pas ? Et deux `incrementAndGet()` à la suite ?** `volatile` garantit la visibilité, pas l'atomicité de « lire, calculer, écrire ». Deux opérations atomiques à la suite ne forment pas une opération atomique. Il faut passer d'un état valide à un autre en **une seule** opération atomique (bloc `synchronized` ou CAS). (`MyAtomicPairInteger`)
12. **Comment `AtomicInteger.incrementAndGet()` est-il codé ?** En Java, un champ `volatile int` et un ajout atomique via `Unsafe`, dont le principe est une boucle CAS (lire, calculer, comparer et écrire, recommencer si raté). Sur x86, la JVM peut le remplacer par une seule instruction (`lock xadd`).
13. **Codez une file bloquante bornée.** Tableau circulaire + `synchronized` + `while (pleine) wait()` / `while (vide) wait()` + `notifyAll()`. Questions qui suivent : pourquoi `while` ? pourquoi `notifyAll` ? comment faire mieux ? Réponse à la dernière : `ReentrantLock` + deux `Condition`, pour ne réveiller que le bon camp. (`MyConcurrentQueue`)
14. **Comment arrêter proprement plusieurs consommateurs ?** Avec une `BlockingQueue` classique : une poison pill par consommateur, envoyée après la fin de tous les producteurs. Avec une seule, un consommateur s'arrête et les autres attendent dans `take()` pour toujours. Autre solution : une file avec `close()` (`MyBlockingQueue`).
