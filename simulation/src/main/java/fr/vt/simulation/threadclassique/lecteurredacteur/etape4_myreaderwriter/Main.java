package fr.vt.simulation.threadclassique.lecteurredacteur.etape4_myreaderwriter;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 *
 * Le problème : une donnée partagée est lue très souvent
 * et modifiée rarement. Avec un synchronized classique,
 * deux lecteurs s'attendent alors que lire en même temps est sans danger.
 * On veut donc autoriser plusieurs lecteurs en parallèle,
 * mais un seul rédacteur à la fois, et jamais de lecture pendant une écriture.
 *
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);


    public static void main(String[] args) throws InterruptedException {

        log.info("start");

        MyNoteBook book = new MyNoteBook("Init");

        List<Thread> threads = List.of(
                new MyReader(book),
                new MyReader(book),
                new MyReader(book),
                new MyWriter(book),
                new MyWriter(book));

        for (Thread t : threads) {
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }

        log.info("finish");
    }
}
