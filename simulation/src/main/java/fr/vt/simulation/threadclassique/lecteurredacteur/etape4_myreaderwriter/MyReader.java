package fr.vt.simulation.threadclassique.lecteurredacteur.etape4_myreaderwriter;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class MyReader extends Thread {

    private static final Logger log = LoggerFactory.getLogger(MyReader.class);

    private MyNoteBook myNoteBook ;

    public MyReader(MyNoteBook myNoteBook) {
        this.myNoteBook = myNoteBook ;
    }

    @Override
    public void run() {
        for (int i = 0; i < 10; i++) {
            try {
                readNoteBook();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }


    void readNoteBook() throws InterruptedException {
        myNoteBook.startReading();
        try {
            Thread.sleep(500);
            String word = myNoteBook.getCurrentBookWord();
            log.info("successfully read book content : {}", word);
        } finally {
            myNoteBook.endReading();
        }
    }
}
