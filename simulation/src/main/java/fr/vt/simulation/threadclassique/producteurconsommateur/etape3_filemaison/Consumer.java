package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_filemaison;

import java.util.ArrayList;
import java.util.List;


class Consumer extends Thread {

    private final MyBlockingQueue<Integer> queue;

    private final List<Integer> received = new ArrayList<>();

    Consumer(String name, MyBlockingQueue<Integer> queue) {
        super(name);
        this.queue = queue;
    }

    @Override
    public void run() {
        try {
            Integer value;
            while ((value = queue.take()) != null) {
                received.add(value);
                System.out.println(getName() + " : consommé " + value);
                Thread.sleep(300);
            }
            System.out.println(getName() + " : terminé (file fermée et vide)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    List<Integer> received() {
        return received;
    }
}
