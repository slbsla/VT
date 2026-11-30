package fr.vt.simulation.threadclassique.producteurconsommateur.etape3_mycustom_queue;

public class Main {

    public static void main(String[] args) throws InterruptedException {


        MyBlockingFifo<String> fifo = new MyBlockingFifo<>(5);

        MyConsumer myConsumer = new MyConsumer(fifo) ;
        MyProducer myProducer = new MyProducer(fifo) ;

        myConsumer.start();
        myProducer.start();

        myConsumer.join();
        myProducer.join();
    }
}
