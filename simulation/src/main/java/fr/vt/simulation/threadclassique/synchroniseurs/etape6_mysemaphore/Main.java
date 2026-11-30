package fr.vt.simulation.threadclassique.synchroniseurs.etape6_mysemaphore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static final int PLACES = 3;
    private static final int VOITURES = 10;

    public static void main(String[] args) {
        // Un permis = une place libre
        MySemaphore parking = new MySemaphore(PLACES);

        for (int i = 1; i <= VOITURES; i++) {

            final int carId = i;

            new Thread(() -> {
                try {
                    log.info("Voiture {} attend une place", carId);

                    // Prend un permis, ou bloque tant qu'aucune place n'est libre
                    parking.acquire();
                    try {
                        log.info("Voiture {} entre dans le parking", carId);
                        Thread.sleep(2000); // stationnement
                        log.info("Voiture {} quitte le parking", carId);
                    } finally {
                        // Rendre le permis dans finally : sinon une exception ferait perdre une place
                        parking.release();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();
        }
    }
}
