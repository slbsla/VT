package fr.vt.simulation.resume;

import java.util.concurrent.StructuredTaskScope;

/**
 *
les Virtual Threads offrent une concurrence massive avec un modèle bloquant simple
la Structured Concurrency organise le cycle de vie, l'annulation et les erreurs des groupes de tâches lancées sur ces threads ;
les Scoped Values propagent le contexte (utilisateur, trace ID) sans la lourdeur ni les risques de FUITE

*/
public class SimpleStructuredConcurrency {

    /**
     *
     * Avanatge : Il n'y a plus de sous-tâches orphelines qui échappent au contrôle de la tâche parente
     *
     * Structured Concurrency (JEP 505) permet de gérer plusieurs tâches concurrentes comme un seul groupe, avec un cycle de vie maîtrisé.
     * L'idée principale : au lieu de lancer plusieurs threads indépendamment, on les regroupe dans un même scope.
     *
     * - Virtual Thread = comment le code s'exécute.
     * - Subtask = représente une tâche concurrente.
     * - Structured Concurrency = comment les tâches sont organisées et contrôlées.

     Pourquoi utiliser Structured Concurrency ?
     - Concurrence : plusieurs tâches s'exécutent simultanément.
     - Performance : utilisation des Virtual Threads pour les opérations bloquantes.
     - Gestion des erreurs : possibilité d'annuler les tâches restantes lorsqu'une tâche échoue.
     - Cycle de vie : les tâches enfants ne dépassent pas la durée de vie de leur scope.
     - Lisibilité : le code concurrent ressemble à du code séquentiel.

     * StructuredTaskScope	Organise les tâches concurrentes
     * scope.fork()	Lance une sous-tâche
     * Subtask	Représente une tâche et son résultat
     * scope.join()	Attend la fin des tâches
     * scope.close()	Ferme le scope et garantit la fin des tâches
     * Joiner Définit comment les résultats et les échecs sont traités
     * Virtual Thread	Exécute la sous-tâche

     */


    static void main(String[] args) throws InterruptedException {

        try (var scope = StructuredTaskScope.open()) {
            // Task 1 : exécutée dans un Virtual Thread (un Subtask s'excute dans une  Virtual Thread
            // scope.fork() lance chaque sous-tâche dans un Virtual Thread.
            var userTask = scope.fork(() -> {
                System.out.println("User Thread: " + Thread.currentThread());
                Thread.sleep(1000);
                return "Samir";
            });
            // Task 2 : exécutée dans un autre Virtual Thread
            var orderTask = scope.fork(() -> {
                System.out.println("Order Thread: " + Thread.currentThread());

                Thread.sleep(1500);

                return 5;
            });

            // les deux dans des scopes différents

            // Attend la fin des deux tâches
            scope.join();

            // Récupération des résultats
            String user = userTask.get();
            int orders = orderTask.get();

            System.out.println("User: " + user);
            System.out.println("Orders: " + orders);

            /**
             * Une précision importante : Subtask n'est pas lui-même un thread. C'est un objet qui permet
             * de suivre une tâche, son état et son résultat. Avec le StructuredTaskScope de Java 25,
             * les tâches forkées sont exécutées sur des Virtual Threads.
             *
             */
        }
     }
}
