package com.cases.pubsubmarket;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

public class Partition {

    private CopyOnWriteArrayList<Consumer> consumers = new CopyOnWriteArrayList<>();
    private LinkedBlockingQueue<MarketUpdate> queue = new LinkedBlockingQueue();
    private Thread worker;

    public Partition() {
        this.worker = new Thread(this::process);
        this.worker.start();
    }

    public void enqueueUpdate(MarketUpdate update){
        this.queue.offer(update);
    }

    private void process() {
        while(true){
            try {
                MarketUpdate update = queue.take();
                for(Consumer c : consumers){
                    c.addUpdate(update);
                }
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void addConsumer(Consumer c) {
        this.consumers.add(c);
    }
}
