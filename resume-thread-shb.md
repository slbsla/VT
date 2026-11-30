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
 