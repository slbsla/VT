package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

import java.util.ArrayDeque;
import java.util.Queue;

public class MyBlockingFifo<T> {

    private final int maxSize;
    private final Object locking = new Object()  ;

    private final Queue<T> stream = new ArrayDeque<T>();

    public MyBlockingFifo(int size) {
        if (size <= 0 )
            throw new IllegalArgumentException("size must be > 0") ;
        this.maxSize = size;
    }

     T  removeElement() throws InterruptedException {

        synchronized(locking) {
            while (stream.isEmpty()) {
                locking.wait();
            }
            T first = stream.remove() ;
            locking.notifyAll();
            return  first ;
        }

    }

     void addElement(T element) throws InterruptedException {
        synchronized(locking) {
            while (stream.size() == maxSize) {
                locking.wait();
            }
            stream.add(element) ;
            locking.notifyAll();
        }
    }
}
