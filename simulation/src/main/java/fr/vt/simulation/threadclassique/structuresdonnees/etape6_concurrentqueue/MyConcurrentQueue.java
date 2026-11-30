package fr.vt.simulation.threadclassique.structuresdonnees.etape6_concurrentqueue;

import java.util.Arrays;
import java.util.Objects;

public class MyConcurrentQueue {

    private final Object lock = new Object();

    private String[] items = new String[0];

    // Nombre d'éléments présents
    private int count;

    // Ajoute en fin de file. Pas de wait() : si le tableau est plein, on l'agrandit
    public void add(String element) {
        Objects.requireNonNull(element, "null est refusé");
        synchronized (lock) {
            if (count == items.length) {
                // tableau plein : on ajoute une case
                items = Arrays.copyOf(items, items.length + 1);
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
            // décale les éléments restants d'une case vers la gauche
            System.arraycopy(items, 1, items, 0, count);
            // libère la référence pour le ramasse-miettes
            items[count] = null;
            return first;
        }
    }

    // Même en lecture, il faut le verrou. La valeur peut changer juste après le retour
    public int size() {
        synchronized (lock) {
            return count;
        }
    }
}
