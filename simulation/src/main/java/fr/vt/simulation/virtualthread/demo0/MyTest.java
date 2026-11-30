package fr.vt.simulation.virtualthread.demo0;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.Temporal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MyTest {

    private static final Logger log = LoggerFactory.getLogger(MyTest.class);

    private static final int NB = 3;
    private static final int NBR_TH = 250;

    public static void main(String[] args) throws InterruptedException {

        ExecutorService platfService = Executors.newFixedThreadPool(NB);

        Instant debut = Instant.now();

        for (int i = 0; i < NBR_TH; i++) {
            platfService.submit(() -> {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }) ;
        }

        long dureeMs = Duration.between(debut, Instant.now()).toMillis();

        log.info("time pl: {}", dureeMs);

        ExecutorService vtService = Executors.newVirtualThreadPerTaskExecutor();


        Instant di = Instant.now();

        for (int i = 0; i < NBR_TH; i++) {
            vtService.submit(() -> {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }) ;
        }

        long end2 = Duration.between(di, Instant.now()).toMillis();

        log.info("time vt : {}", end2);

    }
}
