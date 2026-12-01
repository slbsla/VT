# Lecteurs / rédacteurs : fiches de révision

Package racine : `fr.vt.simulation.threadclassique.lecteurredacteur` (sous-packages `etape1_readwritelock`, `etape2_stampedlock`, `etape3_waitnotify` et `etape4_myreaderwriter`).

Le problème : une donnée partagée est **lue très souvent** et **modifiée rarement**. Avec un `synchronized` classique, deux lecteurs s'attendent alors que lire en même temps est sans danger. On veut donc autoriser **plusieurs lecteurs en parallèle**, mais **un seul rédacteur à la fois**, et jamais de lecture pendant une écriture.

| Étape | Package | Démo | Notion |
|---|---|---|---|
| 1 | `etape1_readwritelock` | `ReadWriteLockDemo` | `ReentrantReadWriteLock` : verrou de lecture partagé, verrou d'écriture exclusif |
| 2 | `etape2_stampedlock` | `StampedLockDemo` | `StampedLock` : lecture **optimiste** sans verrou, validée après coup |
| 3 | `etape3_waitnotify` | `WaitNotifyReadWriteLockDemo` | `MyReadWriteLock` : verrou écrit à la main (`synchronized`, `wait()`, `notifyAll()`), priorité aux rédacteurs |
| 4 | `etape4_myreaderwriter` | `Main` | `MyNoteBook` : version maison de l'auteur, uniquement avec `Object`, `wait()` et `notifyAll()`, **priorité aux lecteurs** |

Ordre d'apprentissage : **1, 2, 3, 4**. Le verrou lecture/écriture classique donne le principe ; le `StampedLock` l'optimise pour les cas où les écritures sont très rares. Ensuite, on réécrit un verrou lecture/écriture pour comprendre son fonctionnement. Enfin, la version maison de l'étape 4 est la plus courte, à réécrire de mémoire en entretien.

Lancer une démo (depuis `simulation/`) :

```bash
mvn -q compile exec:java -Dexec.mainClass=fr.vt.simulation.threadclassique.lecteurredacteur.<package>.<Demo>
```

Chaque fiche suit le même plan : notion, déroulement, avantages, limites, astuces, bonnes pratiques, à retenir.

---

## 1. `ReadWriteLockDemo` : le verrou lecture / écriture

### Notion
Un `ReentrantReadWriteLock` fournit **deux verrous liés** :

| Verrou | Qui peut le détenir en même temps |
|---|---|
| **Lecture** (`readLock()`) | **Plusieurs** lecteurs ensemble |
| **Écriture** (`writeLock()`) | **Un seul** rédacteur, et **aucun lecteur** pendant ce temps |

### Les classes du package

| Classe | Rôle |
|---|---|
| `ReadWriteLockDemo` | Point d'entrée : crée la donnée, 3 lecteurs et 2 rédacteurs, les démarre, `join()`, « Fin du traitement ». |
| `SharedData` | La donnée partagée (une chaîne, « Valeur initiale ») et le verrou. Toute la logique de verrouillage est dans `read()` et `write()`. |
| `Reader` | Thread qui appelle `read()` 3 fois. |
| `Writer` | Thread qui appelle `write("Nouvelle valeur i")` 3 fois. |

`Reader` et `Writer` ne connaissent pas le verrou : c'est `SharedData` qui le porte.

### Déroulement
1. `read()` prend `readLock().lock()`, affiche « <nom> lit : <valeur> », dort 1 s (lecture longue simulée), puis `unlock()` dans un `finally`.
2. `write()` prend `writeLock().lock()`, affiche « <nom> écrit : <valeur> », remplace la donnée, dort 1 s, puis `unlock()` dans un `finally`.
3. Le `sleep(1000)` sert à **rendre le chevauchement visible** : sans lui, les opérations seraient trop courtes pour qu'on les voie.
4. Les lecteurs affichent « lit » presque **en même temps** (lectures parallèles).
5. Les « écrit » arrivent **environ un par seconde** (écriture exclusive).
6. Un rédacteur attend la fin des lecteurs en cours ; les lecteurs attendent la fin du rédacteur. Aucune lecture n'a donc lieu pendant une écriture : on ne lit jamais une valeur en cours de modification.

### Avantages
- **Meilleur parallélisme** qu'un verrou unique quand les lectures dominent.
- Cohérence garantie : lectures et écritures ne se mélangent jamais.
- **Réentrant** : un thread qui détient déjà le verrou peut le reprendre.
- Modes équitable ou non (`new ReentrantReadWriteLock(true)`).

### Limites
- **Pas de montée de verrou** : un thread qui détient le verrou de lecture et demande celui d'écriture se **bloque lui-même** (deadlock). L'inverse est permis (rétrogradation : prendre le verrou de lecture avant de relâcher celui d'écriture).
- **Famine possible** : avec un flot continu de lecteurs, un rédacteur peut attendre longtemps. Le mode équitable règle cela, au prix du débit.
- **Plus coûteux qu'un verrou simple** : gérer deux verrous a un prix. Il n'est rentable que si les lectures sont **nombreuses**, **longues** et plus fréquentes que les écritures. Sinon `synchronized` est plus simple et aussi rapide.
- Les lecteurs doivent **vraiment ne pas modifier** la donnée : le verrou ne le vérifie pas.

### Astuces
- `tryLock()` / `tryLock(délai, unité)` : ne pas bloquer indéfiniment.
- `readLock().newCondition()` n'existe pas (non supporté), contrairement à `writeLock().newCondition()`.
- `getReadLockCount()`, `isWriteLocked()` : utiles pour déboguer.
- Pour des données immuables remplacées en bloc, une `volatile` ou un `AtomicReference` suffit souvent (voir `structuresdonnees`).

### Bonnes pratiques
- **`unlock()` toujours dans un `finally`** : un verrou explicite n'est pas libéré automatiquement. Sans `finally`, une exception laisse le verrou pris et bloque tous les autres threads.
- `lock()` juste **avant** le `try`, pas dedans.
- Garder les sections critiques courtes : pas d'I/O ni de `sleep` en vrai code (la démo en met un pour montrer le parallélisme).
- Encapsuler le verrou dans la classe qui protège la donnée (comme `SharedData`) : les appelants ne manipulent pas le verrou.

### À retenir
> `ReentrantReadWriteLock` : **plusieurs lecteurs OU un seul rédacteur**. `unlock()` dans un `finally`. Pas de montée de verrou lecture vers écriture. Rentable seulement si les lectures dominent.

---

## 2. `StampedLockDemo` : la lecture optimiste

### Notion
Un `StampedLock` ajoute un troisième mode : la **lecture optimiste**. On lit **sans prendre de verrou**, puis on vérifie après coup qu'aucune écriture n'a eu lieu. Chaque verrou renvoie un **stamp** (numéro de version) qu'il faut repasser pour le libérer ou le valider.

| Mode | Appel | Particularité |
|---|---|---|
| Lecture **optimiste** | `tryOptimisticRead()` + `validate(stamp)` | Aucun verrou, aucun blocage |
| Lecture classique | `readLock()` / `unlockRead(stamp)` | Verrou partagé |
| Écriture | `writeLock()` / `unlockWrite(stamp)` | Verrou exclusif |

### Les classes du package

| Classe | Rôle |
|---|---|
| `StampedLockDemo` | Point d'entrée : compte à 1 000, 3 lecteurs, 2 rédacteurs, puis « Solde final ». |
| `BankAccount` | Le compte partagé (`balance`) et le `StampedLock`. Trois méthodes : `getBalanceOptimistic()`, `getBalance()`, `deposit()`. |
| `BalanceReader` | Thread qui consulte le solde 5 fois en lecture optimiste. |
| `DepositWriter` | Thread qui dépose 100, 5 fois. |

### Déroulement
Dans `getBalanceOptimistic()` :
1. `tryOptimisticRead()` renvoie un stamp, **sans bloquer** personne.
2. On **copie** `balance` dans une variable locale.
3. `validate(stamp)` vérifie qu'aucun `writeLock` n'a été pris depuis l'étape 1.
4. Si c'est valide, on renvoie la copie : **aucun verrou n'a été pris**.
5. Sinon (une écriture est passée), la valeur lue est peut-être incohérente : on **relit sous un vrai `readLock()`**.

Dans `deposit()` : `writeLock()`, `balance += 100`, affichage « dépôt : 100.0 | Solde : … », `unlockWrite(stamp)`.

Résultat : les deux rédacteurs font 5 dépôts de 100 chacun, donc le solde final vaut toujours **1 000 + 2 × 5 × 100 = 2 000**. Un lecteur ne voit jamais une valeur incohérente, bien que la plupart du temps il ne prenne aucun verrou.

### Avantages
- **Plus rapide** que `ReentrantReadWriteLock` quand les écritures sont rares : les lecteurs ne se bloquent jamais entre eux ni les uns les autres.
- Les lecteurs ne retardent pas les rédacteurs (ils ne détiennent aucun verrou en mode optimiste), ce qui limite la famine des rédacteurs.
- Possibilité de convertir un verrou : `tryConvertToWriteLock(stamp)`.

### Limites
- **Non réentrant** : un thread qui reprend un verrou qu'il détient déjà se bloque lui-même.
- **Pas de `Condition`**.
- Plus délicat à écrire : il faut copier les valeurs lues dans des variables locales **avant** `validate()`, et prévoir le repli sous verrou.
- La lecture optimiste peut lire des données **incohérentes** avant la validation : le code entre la lecture et `validate()` ne doit rien faire de dangereux avec elles (pas de déréférencement, pas de division).
- Il faut **repasser le bon stamp** à `unlock` : se tromper lève une exception ou corrompt l'état.
- Peu utile si les écritures sont fréquentes : la validation échoue souvent et on relit sous verrou, donc on paye les deux.

### Astuces
- `tryOptimisticRead()` renvoie **0** si un verrou d'écriture est actuellement pris : `validate(0)` est toujours faux, ce cas est donc couvert par le même code.
- Le schéma à retenir : **lire en local, valider, sinon relire sous verrou**.
- `StampedLock` est sorti en Java 8 comme alternative plus performante, pas comme remplaçant systématique.

### Bonnes pratiques
- Copier **tous** les champs lus dans des variables locales, puis valider, puis seulement utiliser ces copies.
- `unlockRead` / `unlockWrite` dans un `finally`, avec le stamp **obtenu** (pas celui d'un autre appel).
- Ne l'utiliser que si on a **mesuré** un gain : en cas de doute, `ReentrantReadWriteLock` est plus simple à raisonner.
- Ne pas mélanger des lectures optimistes avec des verrous de lecture classiques sur la même donnée sans bien comprendre les stamps.

### À retenir
> `StampedLock` : lecture **optimiste** = lire sans verrou, **`validate()`**, et relire sous `readLock` en cas d'échec. Plus rapide si les écritures sont rares, mais **non réentrant** et plus délicat.

---

## 3. `WaitNotifyReadWriteLockDemo` : un verrou écrit à la main

### Notion
`MyReadWriteLock` autorise **plusieurs lecteurs ou un seul rédacteur**, sans `java.util.concurrent`. Un moniteur privé protège trois champs :

| Champ | Rôle |
|---|---|
| `readers` | nombre de lecteurs en cours |
| `writing` | `true` si un rédacteur écrit |
| `waitingWriters` | nombre de rédacteurs en attente |

| Méthode | Attend tant que… | Ensuite |
|---|---|---|
| `lockRead()` | `writing` ou `waitingWriters > 0` | `readers++` |
| `unlockRead()` | n'attend pas | `readers--`, puis `notifyAll()` si c'était le dernier lecteur |
| `lockWrite()` | `writing` ou `readers > 0` | `writing = true` |
| `unlockWrite()` | n'attend pas | `writing = false`, puis `notifyAll()` |

**Priorité aux rédacteurs** : `lockRead()` vérifie aussi `waitingWriters`. Dès qu'un rédacteur attend, les nouveaux lecteurs attendent ; ceux qui lisent déjà terminent normalement.

### Les classes du package

| Classe | Rôle |
|---|---|
| `WaitNotifyReadWriteLockDemo` | Point d'entrée : démarre 3 lecteurs et 2 rédacteurs, les attend avec `join()`, puis affiche la version finale. |
| `MyReadWriteLock` | Le verrou écrit à la main. |
| `SharedData` | La donnée (`version`), protégée par le verrou. |
| `Reader` / `Writer` | Threads qui lisent ou écrivent 3 fois, sans connaître le verrou. |

### Déroulement
1. 3 lecteurs et 2 rédacteurs font chacun **3 opérations** de **300 ms**.
2. `read()` prend le verrou de lecture, affiche la version, attend 300 ms, puis rend le verrou dans un `finally`. Plusieurs lectures peuvent se chevaucher.
3. `write()` prend le verrou d'écriture, lit la version, attend 300 ms, écrit `version + 1`, puis rend le verrou dans un `finally`. Si deux écritures se chevauchaient, une mise à jour pourrait être perdue.
4. Les rédacteurs passent souvent à la suite, car les nouveaux lecteurs attendent tant qu'un rédacteur attend.
5. `main` attend tous les threads avec `join()`, puis affiche `Version finale : 6 (attendu : 6)` : 2 rédacteurs × 3 écritures.

La démo se lit à l'écran, **sans vérification automatique**. Elle ne teste pas l'interruption d'un rédacteur, expliquée plus bas.

### Pourquoi ne pas mettre `synchronized` sur toute la méthode `read()`
Un seul lecteur à la fois pourrait lire. Ici, le moniteur est pris **brièvement** dans `lockRead()` et `unlockRead()`, pour modifier les champs. Il est libre pendant la lecture, donc d'autres lecteurs peuvent entrer.

La visibilité reste garantie : `unlockWrite()` et le `lockRead()` qui suit utilisent le **même moniteur** (*happens-before*). Le lecteur voit donc l'écriture terminée, sans `volatile`.

### Pourquoi `notifyAll()` et pas `notify()`
Lecteurs et rédacteurs attendent sur le même moniteur, mais pas la même chose. Par exemple, un rédacteur **et** un lecteur attendent, et le dernier lecteur en cours termine. `notify()` peut réveiller le lecteur en attente : comme `waitingWriters > 0`, il se remet en attente. Le rédacteur n'est jamais réveillé, et **tout reste bloqué**. De plus, après une écriture, plusieurs lecteurs peuvent repartir ensemble.

### Le piège : un rédacteur interrompu
Des lecteurs peuvent attendre **uniquement** parce que `waitingWriters > 0`. Si ce rédacteur est interrompu, il doit diminuer `waitingWriters` **et** appeler `notifyAll()`. Sinon, ces lecteurs peuvent rester bloqués, même s'ils ont le droit de lire. La démo n'interrompt aucun thread : **elle ne détecterait pas cet oubli**.

```java
waitingWriters++;
try {
    while (writing || readers > 0) monitor.wait();
    writing = true;
} catch (InterruptedException e) {
    monitor.notifyAll();   // réveiller les lecteurs bloqués par ce rédacteur
    throw e;
} finally {
    waitingWriters--;      // fait avant que les threads réveillés reprennent le moniteur
}
```

`notifyAll()` ne relâche pas le moniteur : les threads réveillés ne le reprennent qu'à la sortie du bloc `synchronized`. Ils voient donc la nouvelle valeur de `waitingWriters`.

### Avantages
- Montre ce que fait un verrou lecture/écriture, avec seulement trois champs.
- Un flot de lecteurs ne peut pas bloquer indéfiniment les rédacteurs.
- L'attente peut être interrompue : `lockRead()` et `lockWrite()` laissent remonter `InterruptedException`.

### Limites
- **Famine possible des lecteurs** si des rédacteurs arrivent sans arrêt.
- **Non réentrant** : si un lecteur reprend le verrou de lecture pendant qu'un rédacteur attend, ils s'attendent mutuellement (deadlock). Un rédacteur qui reprend l'un des deux verrous se bloque aussi.
- **Pas de passage de lecture à écriture** : le thread attendrait la fin de sa propre lecture.
- **Pas de propriétaire ni de contrôle** : le verrou ne vérifie ni quel thread le libère, ni s'il était pris. Un `unlockRead()` en trop peut rendre `readers` négatif, et un `unlockWrite()` en trop peut laisser entrer d'autres threads pendant une écriture. `SharedData` l'évite en prenant le verrou avant le `try` et en le rendant dans le `finally`.
- Pas de timeout, pas d'ordre garanti entre rédacteurs, et des réveils inutiles à cause de `notifyAll()`.

### Astuces
- Pour donner la **priorité aux lecteurs**, retirer `waitingWriters > 0` de `lockRead()`. Les rédacteurs risquent alors la famine.
- Dans `unlockRead()`, seul le **dernier** lecteur doit réveiller les autres : avant, aucun rédacteur ne peut entrer.
- Pour s'exercer, écrire un test du rédacteur interrompu : `main` garde le verrou de lecture, un rédacteur attend, puis un lecteur attend. Après `interrupt()` sur le rédacteur, le lecteur doit passer sans que `main` rende son verrou.

### Bonnes pratiques
- `lock…()` **avant** le `try`, `unlock…()` dans le `finally`.
- Toujours `wait()` dans un `while`, car la condition peut être redevenue fausse au réveil.
- Quand un thread abandonne son attente, **annuler ce qu'il a modifié** et réveiller les threads concernés.
- En production, utiliser `ReentrantReadWriteLock`.

### À retenir
> Trois champs sous un moniteur : `readers`, `writing` et `waitingWriters`. Le moniteur est **libre pendant les lectures et les écritures**. Utiliser **`notifyAll()`**, car les threads n'attendent pas tous la même chose, y compris quand un rédacteur est **interrompu**.

---

## 4. `Main` (`etape4_myreaderwriter`) : le lecteur/rédacteur maison

### Notion
Version écrite par l'auteur, **uniquement avec `Object`** : un verrou privé `lock`, `wait()` et `notifyAll()`. Le carnet `MyNoteBook` porte deux champs d'état, protégés par `lock` :

| Champ | Rôle |
|---|---|
| `readers` | nombre de lecteurs en train de lire |
| `writeInProgress` | `true` si un rédacteur écrit |

| Méthode | Attend tant que… | Ensuite |
|---|---|---|
| `startReading()` | `writeInProgress` | `readers++` |
| `endReading()` | n'attend pas | `readers--`, puis `notifyAll()` |
| `startWriting()` | `writeInProgress` ou `readers > 0` | `writeInProgress = true` |
| `endWriting()` | n'attend pas | `writeInProgress = false`, puis `notifyAll()` |

La donnée elle-même (`currentBookWord`) est lue et écrite **hors du verrou**, entre `start…()` et `end…()`. Elle est donc `volatile`.

C'est la version **à priorité aux lecteurs** : contrairement à l'étape 3, il n'y a pas de `waitingWriters`.

### Les classes du package

| Classe | Rôle |
|---|---|
| `Main` | Point d'entrée : un carnet (« Init »), 3 lecteurs et 2 rédacteurs, `start()` puis `join()`. |
| `MyNoteBook` | Le carnet partagé, son verrou et les quatre méthodes `start…` / `end…`, plus `getCurrentBookWord()` / `setCurrentBookWord()`. |
| `MyReader` | Thread qui lit 10 fois ; chaque lecture dure 500 ms. |
| `MyWriter` | Thread qui écrit 5 fois « new text i done by <thread> » ; chaque écriture dure 1 s. |

Lancer (depuis `simulation/`) :

```bash
mvn -q compile exec:java -Dexec.mainClass=fr.vt.simulation.threadclassique.lecteurredacteur.etape4_myreaderwriter.Main
```

### Déroulement
1. Un lecteur appelle `startReading()` **avant** le `try`, lit et logue dans le `try`, puis appelle `endReading()` dans le `finally`.
2. Un rédacteur fait de même avec `startWriting()`, `setCurrentBookWord()` et `endWriting()`.
3. Le verrou n'est pris que **brièvement**, dans les `start…` / `end…`. Pendant les 500 ms d'une lecture, il est libre : les autres lecteurs entrent aussi.
4. Un rédacteur qui arrive pendant des lectures attend que `readers` retombe à 0.

Extrait de sortie (les messages sont en anglais, choix de l'auteur) :

```
can not write , is write in progress ?  : false how many readers ? : 3
successfully read book content : Init
successfully read book content : Init
successfully read book content : Init
...
successfully written in book : new text 0 done by Thread-4
...
finish
```

À observer :
- `how many readers ? : 3` : trois lecteurs lisent **en même temps**.
- Au total, 30 lectures et 10 écritures, puis `finish` : aucun blocage.
- **Famine des rédacteurs** : les lecteurs se relaient et `readers` ne retombe presque jamais à 0. Les écritures passent donc surtout **en fin d'exécution**, une fois les lecteurs terminés.

### Les erreurs rencontrées en l'écrivant
Ce sont les pièges classiques de l'exercice, à connaître pour l'entretien :

| Erreur | Conséquence |
|---|---|
| L'appelant lève `writeInProgress = true` **avant** d'appeler `write()`, qui attend tant que ce drapeau est vrai | Le rédacteur **s'attend lui-même** : tout le programme bloque. |
| Les compteurs sont modifiés sous `this` (méthodes `synchronized`), mais on attend sur `lock` | Personne ne fait `lock.notifyAll()` quand l'état change : **réveil perdu**, les threads dorment pour toujours. |
| La lecture se fait **dans** le `synchronized`, avec `end…()` appelé aussitôt | Correct, mais c'est un simple verrou exclusif : **aucune lecture en parallèle**. |
| `startWriting()` ne met jamais `writeInProgress` à `true` | Les `while` ne bloquent jamais : aucune exclusion. |
| Un lecteur appelle `endWriting()` au lieu de `endReading()` | Il libère le drapeau d'un rédacteur en train d'écrire. |
| `start…()` placé **dans** le `try` | Si l'attente est interrompue, le `finally` libère ce qui n'a jamais été pris : `readers` devient négatif, ou un autre rédacteur perd son drapeau. |

Une sortie qui « a l'air bonne » ne prouve rien : les logs faits hors verrou peuvent apparaître dans un ordre différent de celui des écritures réelles. Pour vérifier, il faut regarder le compteur `readers` (il doit dépasser 1).

### Avantages
- Le plus court des verrous lecture/écriture : deux champs, quatre méthodes. Facile à réécrire de mémoire.
- Vraies lectures parallèles : le verrou ne protège que l'état, jamais la lecture.

### Limites
- **Famine des rédacteurs** : un flot continu de lecteurs bloque les rédacteurs (visible dans la démo). La parade est le compteur `waitingWriters` de l'étape 3.
- **Non réentrant**, sans propriétaire ni contrôle : un `end…()` en trop casse l'état, comme pour `MyReadWriteLock`.
- `notifyAll()` à chaque `endReading()` : réveils inutiles. Seul le dernier lecteur (`readers == 0`) a besoin de réveiller.

### Bonnes pratiques
- `start…()` **avant** le `try`, `end…()` dans le `finally`.
- Un **seul** moniteur pour l'état testé dans le `while`, sa modification et le `notifyAll()`.
- C'est `startWriting()` qui lève le drapeau, **après** avoir attendu.
- Donnée lue hors verrou : `volatile`.

### À retenir
> Le verrou protège **les compteurs**, pas la donnée : on entre (`start…`), on travaille hors verrou, on sort (`end…` dans un `finally`). Sans `waitingWriters`, ce sont les **lecteurs** qui ont la priorité, et les rédacteurs risquent la famine.

---

## Comparatif : `synchronized`, `ReentrantReadWriteLock`, `StampedLock`, `MyReadWriteLock`

| | `synchronized` | `ReentrantReadWriteLock` | `StampedLock` | `MyReadWriteLock` (étape 3) |
|---|---|---|---|---|
| Lecteurs en parallèle | non | oui | oui (et lecture sans verrou) | oui |
| Réentrant | oui | oui | **non** | **non** |
| `Condition` | `wait` / `notify` | oui (écriture) | non | non |
| Montée lecture vers écriture | sans objet | impossible (deadlock) | possible (`tryConvertToWriteLock`) | impossible (deadlock) |
| Complexité d'usage | la plus simple | moyenne | la plus délicate (stamps, validation) | moyenne, mais le verrou est délicat à écrire |
| À choisir quand | peu de contention | lectures nombreuses et longues | lectures très nombreuses, écritures rares, performance mesurée | pour comprendre et s'entraîner aux entretiens |

## Questions d'entretien fréquentes

1. **À quoi sert un `ReadWriteLock` ?** Autoriser plusieurs lecteurs simultanés mais un seul rédacteur exclusif.
2. **Peut-on prendre le verrou d'écriture quand on détient celui de lecture ?** Non : le thread se bloque lui-même. L'inverse (rétrogradation) est permis.
3. **Pourquoi `unlock()` dans un `finally` ?** Un verrou explicite n'est pas libéré automatiquement : une exception le laisserait pris.
4. **Qu'est-ce que la famine des rédacteurs ?** Un flot continu de lecteurs empêche un rédacteur d'obtenir le verrou. Le mode équitable l'atténue.
5. **Qu'est-ce qu'une lecture optimiste ?** Lire sans verrou, puis vérifier avec `validate(stamp)` qu'aucune écriture n'a eu lieu ; sinon relire sous verrou.
6. **Pourquoi copier les champs dans des variables locales avant `validate()` ?** Les données lues avant la validation peuvent être incohérentes : on ne les utilise qu'après un `validate()` réussi.
7. **`StampedLock` est-il réentrant ?** Non, et il n'a pas de `Condition`.
8. **Quand préférer un simple `synchronized` ?** Peu de contention, ou écritures aussi fréquentes que les lectures : le verrou lecture/écriture ne rapporte alors rien.
9. **Codez un verrou lecture/écriture avec `wait` et `notifyAll`.** Trois champs sous un moniteur privé : `readers`, `writing` et `waitingWriters`. Un lecteur attend si un rédacteur écrit ou attend ; un rédacteur attend si quelqu'un lit ou écrit. Le moniteur n'est pas gardé pendant la lecture ou l'écriture. (`MyReadWriteLock`)
10. **Pourquoi `notifyAll()` dans ce verrou ?** Lecteurs et rédacteurs attendent sur le même moniteur pour des raisons différentes. `notify()` peut réveiller un thread qui ne peut pas avancer, et tout le monde reste bloqué.
11. **Comment donner la priorité aux rédacteurs, et quel est le risque ?** On fait attendre les nouveaux lecteurs tant que `waitingWriters > 0`. Le risque est la famine des lecteurs. Il faut aussi réveiller les lecteurs si un rédacteur abandonne son attente (interruption).
12. **Pourquoi `start…()` avant le `try` et pas dedans ?** Si l'attente est interrompue, rien n'a été pris : le `finally` ne doit rien libérer. Sinon `readers` devient négatif, ou on retire le drapeau d'un autre rédacteur. (`etape4_myreaderwriter`)
