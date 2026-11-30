package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_filemaison;

class Producer extends Thread {

    private final MyBlockingQueue<Integer> queue;
    private final int first;
    private final int last;

    Producer(String name, MyBlockingQueue<Integer> queue, int first, int last) {
        super(name);
        this.queue = queue;
        this.first = first;
        this.last = last;
    }

    @Override
    public void run() {
        try {
            for (int i = first; i <= last; i++) {
                queue.put(i); // bloque si la file est pleine (contre-pression)
                System.out.println(getName() + " : produit " + i);
                Thread.sleep(100);
            }
            // Le producteur ne ferme pas la file : un autre producteur peut encore s'en servir
            System.out.println(getName() + " : terminé");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}