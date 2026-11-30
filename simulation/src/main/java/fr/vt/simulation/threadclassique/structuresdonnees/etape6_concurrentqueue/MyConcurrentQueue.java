package fr.vt.simulation.threadclassique.structuresdonnees.etape6_concurrentqueue;

import java.util.Objects;

/**
 * File bloquante bornée maison, équivalent simplifié d'{@code ArrayBlockingQueue}.
 *
 * But : permettre à des producteurs et des consommateurs d'échanger des éléments en toute sécurité,
 * avec contre-pression : {@link #put} attend tant que la file est pleine, {@link #take} attend tant qu'elle est vide.
 *
 * Entrée : une capacité (nombre maximal d'éléments), strictement positive.
 *
 * Sortie : les éléments dans l'ordre d'insertion (FIFO).
 *
 * Schéma : un tableau circulaire ({@code head} = prochain élément à lire, {@code tail} = prochaine case libre,
 * {@code count} = nombre d'éléments), protégé par un seul moniteur. On attend avec {@code wait()} dans une boucle
 * {@code while}, et on réveille avec {@code notifyAll()}. Repose uniquement sur {@code synchronized} et
 * {@code wait/notifyAll}, jamais sur {@code java.util.concurrent}.
 *
 * @param <T> type des éléments ; {@code null} est refusé (comme dans toute {@code BlockingQueue}).
 */
public class MyConcurrentQueue<T> {

    private final Object[] items;
    private int head;   // indice du prochain élément à prendre
    private int tail;   // indice de la prochaine case où insérer
    private int count;  // nombre d'éléments présents

    // Verrou privé plutôt que « this » : un code extérieur ne peut pas le prendre, ni appeler notify dessus.
    private final Object lock = new Object();

    public MyConcurrentQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacité invalide : " + capacity);
        }
        this.items = new Object[capacity];
    }

    /**
     * Ajoute un élément en fin de file, en attendant qu'une place se libère si la file est pleine.
     */
    public void put(T element) throws InterruptedException {
        Objects.requireNonNull(element, "null est refusé");
        synchronized (lock) {
            // while et pas if : au réveil, un autre producteur a pu reprendre la place libérée,
            // et un réveil peut aussi être intempestif (spurious wakeup).
            while (count == items.length) {
                lock.wait(); // relâche le verrou pendant l'attente, le reprend au réveil
            }
            items[tail] = element;
            tail = (tail + 1) % items.length; // tableau circulaire : on repart à 0 après la dernière case
            count++;
            // notifyAll et pas notify : producteurs et consommateurs attendent sur le même moniteur ;
            // notify pourrait réveiller un autre producteur au lieu d'un consommateur (signal perdu).
            lock.notifyAll();
        }
    }

    /**
     * Retire et renvoie l'élément en tête de file, en attendant qu'il y en ait un si la file est vide.
     */
    @SuppressWarnings("unchecked")
    public T take() throws InterruptedException {
        synchronized (lock) {
            while (count == 0) {
                lock.wait();
            }
            T element = (T) items[head];
            items[head] = null; // on libère la référence pour le ramasse-miettes
            head = (head + 1) % items.length;
            count--;
            lock.notifyAll(); // une place s'est libérée : réveiller les producteurs en attente
            return element;
        }
    }

    /**
     * Nombre d'éléments présents. Sous verrou pour lire la valeur à jour ; elle peut changer juste après le retour.
     */
    public int size() {
        synchronized (lock) {
            return count;
        }
    }

    public int capacity() {
        return items.length;
    }
}
