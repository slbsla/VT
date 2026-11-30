package fr.vt.simulation.threadclassique.producteurconsommateur.etape1_waitnotify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedList;
import java.util.Queue;

class BoundedBuffer {

    private static final Logger log = LoggerFactory.getLogger(BoundedBuffer.class);

    private static final int CAPACITY = 5;

    private final Queue<Integer> queue = new LinkedList<>();

    // use synchronized for concurrency
    synchronized void produce(int value) throws InterruptedException {
        // on bloque la production tant que la file est pleine et attendre un notify de consommateur
        while (queue.size() == CAPACITY) {
            log.info("Buffer plein : producteur en attente");
            wait();
        }
        // si on la file n'est pas pleine on produit et on notifiy un eventuel consommateur
        // (si les consommateur sont bloqué pour la consommation à cause d'une file eventuellement vide )
        queue.add(value);
        log.info("Produit : {}", value);
        // Réveille le consommateur qui attend peut-être un élément
        notifyAll();
    }

    // synchronized pour consume : car la consommation enleve un element de la file
    synchronized int consume() throws InterruptedException {
        // on reste bloqué tant que la file est vide
        while (queue.isEmpty()) {
            log.info("Buffer vide : consommateur en attente");
            wait();
        }
        // on consomme si la file n'est pas vide
        int value = queue.poll();
        log.info("Consommé : {}", value);
        // Réveille le producteur qui attend peut-être une place libre
        notifyAll();
        return value;
    }
}
