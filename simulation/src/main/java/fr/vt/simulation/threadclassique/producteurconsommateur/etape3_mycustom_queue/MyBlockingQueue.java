package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;

class MyBlockingQueue<T> {

    private final Queue<T> items = new ArrayDeque<>();
    private final int capacity;
    private boolean closed;

    private final Object lock = new Object();

    MyBlockingQueue(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException("capacité invalide : " + capacity);
        }
        this.capacity = capacity;
    }


    void put(T element) throws InterruptedException {
        Objects.requireNonNull(element, "null est refusé");
        synchronized (lock) {
            while (!closed && items.size() == capacity) {
                lock.wait(); // relâche le verrou pendant l'attente, le reprend avant de continuer
            }
            if (closed) {
                throw new IllegalStateException("file fermée");
            }
            items.add(element);
            lock.notifyAll();
        }
    }

    // Retire l'élément le plus ancien
    T take() throws InterruptedException {
        synchronized (lock) {
            while (!closed && items.isEmpty()) {
                lock.wait();
            }
            // On teste « vide » et non « fermée » : après close(), les éléments restants sont encore distribués
            if (items.isEmpty()) {
                return null;
            }
            T element = items.remove();
            lock.notifyAll();
            return element;
        }
    }

    //Ferme la file
    void close() {
        synchronized (lock) {
            closed = true;
            lock.notifyAll();
        }
    }
}
