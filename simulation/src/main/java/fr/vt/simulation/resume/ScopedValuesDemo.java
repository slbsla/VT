package fr.vt.simulation.resume;

import java.lang.ScopedValue;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

public class ScopedValuesDemo {

    private static final ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();

    private static final ScopedValue<String> CURRENT_USER =  ScopedValue.newInstance();

    static void main(String[] args) {

        /**
         * Les Scoped Values permettent de résoudre le problème de passage
         * de parmètres d'un couche à une autre dans une context concurentiel
         * La valeur est accessible pendant l'exécution dans cette portée et ses appels imbriqués.
         *
         * Avant Java 21 on peut utiliser LocalThread (set, remove au sein d'une execution propore)
         * le risque est d'oublier le remove
         *
         * Avec ScopedValue les variables sont immutable durant l'execution on ne peut pas le modifier
         *
         * Avanatages : Nettoyage Automatique avec le garbage
         *
         */
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, 5).forEach(_ -> executor.submit(() -> {
                ScopedValue.where(REQUEST_ID, "e75b6774-580c-41f1-8c70-bb6a8be40591")
                        .where(CURRENT_USER, "SAMIR")
                        .run(ScopedValuesDemo::auditService);
            }));
        }
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, 5).forEach(i -> executor.submit(() -> {
                ScopedValue.where(REQUEST_ID, "e75b6774-580c-41f1-8c70-0000000000")
                        .where(CURRENT_USER, "LACHIHEB")
                        .run(ScopedValuesDemo::auditService);
            }));
        }
        // not possible
        // repositoryService();
    }

    private static void auditService() {
        System.out.println(
            "[" + REQUEST_ID.get() + "] Utilisateur : " + CURRENT_USER.get()
        );
        businessService();
    }

    private static void businessService() {
        System.out.println("Business Service exécuté pour " + CURRENT_USER.get());
        repositoryService();
    }

    private static void repositoryService() {
        System.out.println("Repository Service - Request ID : "  + REQUEST_ID.get());
    }
}
