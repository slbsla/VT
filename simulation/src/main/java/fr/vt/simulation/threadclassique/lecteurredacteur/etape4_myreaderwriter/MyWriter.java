package fr.vt.simulation.threadclassique.lecteurredacteur.etape4_myreaderwriter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyWriter extends  Thread{

    private static final Logger log = LoggerFactory.getLogger(MyWriter.class);


    private MyNoteBook myNoteBook ;

    public MyWriter(MyNoteBook myNoteBook) {
        this.myNoteBook = myNoteBook ;
    }


    @Override
    public void run() {
        for (int i = 0; i < 5; i++) {
            try {
                writeNoteBook("new text " + i + " done by " + Thread.currentThread().getName() );
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    void writeNoteBook(String word) throws InterruptedException {
        myNoteBook.startWriting();
        try {
            Thread.sleep(1000);
            myNoteBook.setCurrentBookWord(word);
            log.info("successfully written in book : {}", word);
        }finally {
            myNoteBook.endWriting();
        }
    }
}
