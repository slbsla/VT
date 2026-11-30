package fr.vt.simulation.threadclassique.lecteurredacteur.etape2_stampedlock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thread lecteur de la démo StampedLock.
 *
 * But : consulter le solde en lecture optimiste.
 *
 * Entrée : le compte partagé et le nom du thread.
 *
 * Sortie : 5 lignes "<nom> consulte le solde : <solde>".
 */
class BalanceReader extends Thread {

    private static final Logger log = LoggerFactory.getLogger(BalanceReader.class);

    private final BankAccount account;

    BalanceReader(BankAccount account, String name) {
        super(name);
        this.account = account;
    }

    @Override
    public void run() {
        for (int i = 0; i < 5; i++) {
            log.info("{} consulte le solde : {}", getName(), account.getBalanceOptimistic());
        }
    }
}
