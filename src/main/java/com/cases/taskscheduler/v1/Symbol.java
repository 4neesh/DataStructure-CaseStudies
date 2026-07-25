package com.cases.taskscheduler.v1;

import com.cases.taskscheduler.Order;

import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class Symbol {

    private PriorityQueue<Order> queue = new PriorityQueue<>();
    private AtomicInteger openQuantity = new AtomicInteger(0);
    private Set<Integer> nonOpenOrders = ConcurrentHashMap.newKeySet();
    private ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public Order getNext(long millis){
        lock.readLock().lock();
        try {
            while (queue.peek().isValid(millis) && !nonOpenOrders.contains(queue.peek().getOrderId())) {
                queue.poll();
            }
        }
        finally{
            lock.readLock().unlock();
        }
        return queue.peek();

    }

    public void addToNonOpenOrders(Integer orderId){
        lock.writeLock().lock();
        try {
            nonOpenOrders.add(orderId);
        }
        finally{
            lock.writeLock().unlock();
        }
    }

    public void updateQuantity(int quantity) {
        this.openQuantity.addAndGet(-quantity);
    }

    public int getOpenQuantity() {
        return this.openQuantity.get();
    }
}
