package fr.vt.simulation.threadclassique.lecteurredacteur.etape4_myreaderwriter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyNoteBook {

    private static final Logger log = LoggerFactory.getLogger(MyNoteBook.class);


    private final Object lock = new Object() ;

    private boolean writeInProgress  = false;
    private int readers = 0;

    public MyNoteBook(String currentBookWord) {
        this.currentBookWord = currentBookWord;
    }



    private volatile String currentBookWord ;


    public void endWriting()  {
        synchronized (lock) {
            this.writeInProgress = false;
            lock.notifyAll();
        }
    }

    public void endReading()  {
        synchronized (lock) {
            readers--;
            lock.notifyAll();
        }
    }

    public void startReading() throws InterruptedException {
        synchronized (lock) {
            while (writeInProgress) {
                log.info("can not read , is write in progress ?  : {}", writeInProgress);
                lock.wait();
            }
            readers++;
        }
    }

    public void startWriting() throws InterruptedException {
        synchronized (lock) {
            while (writeInProgress || readers > 0) {
                log.info("can not write , is write in progress ?  : {} how many readers ? : {}", writeInProgress, readers);
                lock.wait();
            }
            writeInProgress = true;
        }
    }

    public String getCurrentBookWord() {
        return currentBookWord;
    }

    public void setCurrentBookWord(String currentBookWord) {
        this.currentBookWord = currentBookWord;
    }
}
