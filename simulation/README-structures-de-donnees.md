# Structures de données thread-safe : fiches de révision

Package racine : `fr.vt.simulation.threadclassique.structuresdonnees` (les packages `etape1_atomicinteger` à `etape6_concurrentqueue` ci-dessous en sont des sous-packages).

Fil conducteur : **comment modifier une donnée partagée sans perdre d'écriture**. Les trois premières étapes le font avec le **CAS** (Compare-And-Swap) sur une variable ; la quatrième passe à une map entière. Les étapes 5 et 6 **réécrivent** deux structures à la main, avec `synchronized` : un entier atomique et une file thread-safe.

| Étape | Package | Démo | Notion |
|---|---|---|---|
| 1 | `etape1_atomicinteger` | `AtomicIntegerDemo` | `AtomicInteger`, CAS sur un entier |
| 2 | `etape2_atomiclong` | `AtomicLongDemo` | `AtomicLong` vs `LongAdder` sous forte contention |
| 3 | `etape3_atomicreference` | `AtomicReferenceDemo` | `AtomicReference`, CAS sur un objet |
| 4 | `etape4_concurrenthashmap` | `ConcurrentHashMapDemo` | `HashMap` vs `ConcurrentHashMap` |
| 5 | `etape5_atomicpair` | `Demo` | `MyAtomicPairInteger` : entier atomique maison, toujours **pair** |
| 6 | `etape6_concurrentqueue` | `Main` | `MyConcurrentQueue` : file de `String` maison, sans limite de taille et sans attente |

Les étapes sont numérotées dans l'ordre d'apprentissage conseillé :

| Ordre | Notion | Pourquoi à cette place |
|---|---|---|
| 1 | `AtomicInteger` | C'est le plus simple, et il rejoint la démo de race condition déjà écrite (`RaceConditionDemo`) : on corrige `counter++` sans `synchronized`. |
| 2 | `AtomicLong` / `LongAdder` | Même compteur en 64 bits, mais sous **forte contention** : on voit la limite du CAS (les réessais) et comment `LongAdder` la contourne. |
| 3 | `AtomicReference` | Il généralise le CAS à n'importe quel objet (`compareAndSet` dans une boucle de réessai). |
| 4 | `ConcurrentHashMap` | Son atomicité (`merge`, `compute`, `putIfAbsent`) devient plus facile à comprendre une fois le CAS vu. |
| 5 | `MyAtomicPairInteger` | Après avoir utilisé les atomiques du JDK, on en écrit un soi-même, avec un invariant à protéger. |
| 6 | `MyConcurrentQueue` | On passe d'une seule variable à un état complet (tableau et compteur) : tous les accès passent par le même verrou. |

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

## 6. `Main` : une file thread-safe maison (`MyConcurrentQueue`)

### Notion
`MyConcurrentQueue` est une file FIFO de **`String`**, **sans limite de taille** et **sans attente de place ou d'élément**. Elle s'utilise comme `ConcurrentLinkedQueue`, mais fonctionne autrement : un **tableau qui s'agrandit**, protégé par un **verrou privé**. Celle du JDK utilise des nœuds chaînés et le **CAS**, sans verrou.

API :
- `add(String)` ajoute en fin de file (`null` est refusé) ;
- `String retrieve()` retire l'élément le plus ancien, ou renvoie `null` **tout de suite** si la file est vide ;
- `int size()` renvoie le nombre d'éléments.

```java
public void add(String element) {
    Objects.requireNonNull(element, "null est refusé");
    synchronized (lock) {
        if (count == items.length) {
            items = Arrays.copyOf(items, items.length + 1); // plein : on ajoute une case
        }
        items[count] = element;
        count++;
    }
}

public String retrieve() {
    synchronized (lock) {
        if (count == 0) {
            return null;
        }
        String first = items[0];
        count--;
        System.arraycopy(items, 1, items, 0, count); // décale les éléments restants
        items[count] = null;
        return first;
    }
}
```

### Pourquoi pas de `wait()` ni de `notifyAll()`
- La file n'est **jamais pleine** : `add()` n'attend pas de place.
- Si elle est **vide**, `retrieve()` renvoie `null` au lieu d'attendre.

Aucun thread n'attend une condition, donc il n'y a personne à réveiller. Les threads peuvent seulement attendre **brièvement le verrou**. Pour une file qui attend (bloquante), voir `MyBlockingFifo` (`producteurconsommateur.etape3_mycustom_queue`).

### Comment le tableau s'agrandit
Un tableau Java a une **taille fixe**. Celui de la file est **vide** au départ (`new String[0]`). Quand il est plein (`count == items.length`), `Arrays.copyOf` crée un tableau avec **une case de plus** et y recopie **tous** les éléments. Le premier ajout n'est pas un cas particulier : 0 + 1 = 1. Les cases libérées par `retrieve()` sont réutilisées, sans nouvelle copie pour agrandir le tableau.

**`+ 1` ou `* 2` ?** `+ 1` est plus simple, mais si on ajoute sans retirer, chaque ajout recopie tout. En doublant la taille, les copies deviennent rares. Nombre total d'éléments recopiés en partant d'une file vide, sans retrait :

| Ajouts | `+ 1` (`MyConcurrentQueue`) | `* 2` |
|---|---|---|
| 10 | 45 | 15 |
| 1 000 | 499 500 | 1 023 |
| 40 000 | 799 980 000 | 65 535 |
| n | O(n²) | O(n), donc O(1) en moyenne par ajout (coût *amorti*) |

Avec `* 2`, un tableau vide doit être traité à part, car 0 × 2 = 0. `ArrayList` suit le même principe, mais agrandit son tableau d'environ 50 % à chaque fois.

Le plus ancien élément est toujours dans la case 0. `retrieve()` le retire, puis **décale** les autres d'une case vers la gauche.

**Piège :** ne pas écrire `synchronized (items)`. Comme `items` change quand le tableau grandit, deux threads pourraient utiliser **deux verrous différents**. D'où l'objet `lock`, qui est `final`.

### Et le tableau circulaire ?
Dans une file **bornée** comme `ArrayBlockingQueue`, on réutilise les cases libérées : après la dernière, on revient à la case 0 avec `(i + 1) % capacité`. Il n'y a donc ni éléments à décaler, ni tableau à agrandir.

`MyConcurrentQueue` n'en utilise pas : le décalage est plus simple à écrire, mais plus lent.

| Solution | Code | Retirer le premier élément |
|---|---|---|
| **Tableau avec décalage** (`MyConcurrentQueue`) | Simple | O(n) |
| `ArrayList` | Très simple | O(n) : elle décale aussi |
| Tableau circulaire | Plus complexe, surtout pour l'agrandir | O(1) |
| `ArrayDeque` (tableau circulaire qui s'agrandit) | Très simple | O(1) |

Aucune n'est thread-safe sans verrou.

### Déroulement
1. **Ajouts** : **2 threads** ajoutent chacun **1 000** éléments. Après les `join()`, la taille doit être de **2 000**.
2. **Retraits** : 2 autres threads en retirent chacun **1 000**. Après les `join()`, la taille doit être de **0**.

La démo se lit à l'écran : elle affiche la taille obtenue et la taille attendue. Elle ne vérifie ni l'ordre, ni les doublons.

Les retraits commencent **après** tous les ajouts, donc `retrieve()` ne renvoie jamais `null` ici. Si des ajouts étaient encore en cours, `null` voudrait seulement dire « vide **pour l'instant** ».

Pour voir le problème, retirer le `synchronized` de `add()` et de `retrieve()` : des éléments peuvent être perdus et des exceptions peuvent apparaître. Le résultat change à chaque exécution.

### Avantages
- Aucune collection Java : un tableau, un compteur et un seul verrou. Facile à expliquer en entretien.
- Pas d'attente d'une place ou d'un élément, donc pas de `InterruptedException` à gérer.
- Le verrou privé empêche un code extérieur de bloquer la file.

### Limites
- **Pas de contre-pression** : si les producteurs sont trop rapides, la file grossit jusqu'à l'`OutOfMemoryError`.
- **Pas d'attente d'un élément** : rappeler `retrieve()` en boucle sur une file vide utilise inutilement le processeur (*busy waiting*). Dans ce cas, utiliser une file bloquante.
- **Un seul verrou** : les ajouts et les retraits se font un par un.
- **Ajout lent quand le tableau est plein** : `add()` recopie tous les éléments (O(n)) **en gardant le verrou**. Pour aller plus vite, doubler la taille.
- **Retrait lent si la file est grande** : `retrieve()` décale tous les éléments restants (O(n)) **en gardant le verrou**, donc les autres threads attendent plus longtemps.
- Le tableau **ne rétrécit jamais** : après un pic, il garde sa grande taille, même si la file est vide.

### Astuces
- Tester `null` avant d'utiliser le résultat : `queue.retrieve().length()` lève une `NullPointerException` si la file est vide.
- `add()` refuse `null` : un `null` renvoyé par `retrieve()` veut donc toujours dire « vide ».
- Après le décalage, mettre l'ancienne dernière case à `null` : sinon, le tableau garde une référence en trop et le ramasse-miettes ne peut pas libérer l'objet.
- Avec `String[]`, aucun cast n'est nécessaire. Pour accepter n'importe quel type, il faudrait une classe générique `MyConcurrentQueue<T>` : Java interdit `new T[10]`, donc on utiliserait un `Object[]` et un cast vers `T` dans `retrieve()`.
- `if (queue.size() > 0) queue.retrieve()` ne garantit pas d'obtenir un élément (check-then-act) : un autre thread peut passer entre les deux appels. Appeler directement `retrieve()` et tester `null`.

### Bonnes pratiques
- Protéger **tous** les accès avec le même verrou, même la lecture dans `size()`.
- Ne pas logger dans les boucles de la démo.
- En production : `ConcurrentLinkedQueue` si on ne veut pas attendre, ou une `BlockingQueue` **bornée** pour la contre-pression.

### À retenir
> Tableau + compteur + **un même verrou `final` pour tous les accès** = file thread-safe. Tableau plein : on ajoute une case (simple, mais O(n) ; doubler la taille serait plus rapide). Retrait : on décale (simple, mais O(n)). Sans limite et sans attente : pas de `wait()`, mais **pas de contre-pression**. `retrieve()` teste et retire en **une seule** opération atomique.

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
| Passer des éléments entre threads, sans attendre | `ConcurrentLinkedQueue` (CAS ; `MyConcurrentQueue` offre le même usage, avec un verrou) |
| Passer des éléments entre threads, avec contre-pression | `ArrayBlockingQueue` (`MyBlockingFifo` pour comprendre l'attente et les réveils) |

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
13. **Codez une file bloquante bornée.** `ArrayDeque` et capacité maximale (ou tableau circulaire) + `synchronized` + `while (pleine) wait()` / `while (vide) wait()` + `notifyAll()`. Questions qui suivent : pourquoi `while` ? pourquoi `notifyAll` ? comment faire mieux ? Réponse à la dernière : `ReentrantLock` + deux `Condition`, pour ne réveiller que le bon camp. (`MyBlockingFifo`, dans `producteurconsommateur.etape3_mycustom_queue`)
14. **Comment arrêter proprement plusieurs consommateurs ?** Avec une `BlockingQueue` classique : une poison pill par consommateur, envoyée après la fin de tous les producteurs. Avec une seule, un consommateur s'arrête et les autres attendent dans `take()` pour toujours. Autre solution : une file maison avec `close()`, qui réveille tous les threads en attente.
