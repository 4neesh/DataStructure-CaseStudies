package com.practice.cc_5;

import java.util.PriorityQueue;

public class Symbol {

    private int openQuantity;
    private PriorityQueue<Order> priorityQueue = new PriorityQueue<>();

    public Order getNext(long currentTimeMillis) {
        Order o = priorityQueue.peek();
        while(o.getTimestamp() + o.getTimeToLive() < currentTimeMillis || !o.isOpen()){
            priorityQueue.poll();
        }
        return priorityQueue.poll();
    }

    public void addNewOrder(Order o){
        this.openQuantity += o.getQuantity();
        this.priorityQueue.add(o);
    }

    public void updateQuantity(Order order) {
        this.openQuantity -= order.getQuantity();
    }

    public int getOpenQuantity() {
        return openQuantity;
    }
}
