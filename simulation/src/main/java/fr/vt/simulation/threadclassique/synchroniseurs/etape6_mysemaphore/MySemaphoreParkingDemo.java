package fr.vt.simulation.threadclassique.synchroniseurs.etape6_mysemaphore;

/**
 * Démo MySemaphore : 10 voitures se partagent un parking de 3 places.
 *
 * À observer : jamais plus de 3 voitures garées en même temps ; les autres attendent une sortie.
 *
 * Lancer : {@code mvn -q compile exec:java -Dexec.mainClass=fr.vt.simulation.threadclassique.synchroniseurs.etape6_mysemaphore.MySemaphoreParkingDemo}
 */
public class MySemaphoreParkingDemo {

    private static final int PLACES = 3;
    private static final int CARS = 10;

    public static void main(String[] args) {
        MySemaphore parking = new MySemaphore(PLACES);

        for (int i = 1; i <= CARS; i++) {
            int carId = i;
            new Thread(() -> park(parking, carId)).start();
        }
    }

    private static void park(MySemaphore parking, int carId) {
        try {
            System.out.println("Voiture " + carId + " attend une place");
            parking.acquire();
            try {
                System.out.println("Voiture " + carId + " entre dans le parking");
                Thread.sleep(500);
                System.out.println("Voiture " + carId + " quitte le parking");
            } finally {
                parking.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
