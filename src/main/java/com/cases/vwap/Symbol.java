package com.cases.vwap;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.concurrent.locks.ReentrantLock;

public class Symbol {

    private final long window;
    private final ArrayDeque<Trade> liveTrades;
    private int totalQuantity;
    private BigDecimal totalPriceByQuantity;
    private ReentrantLock lock = new ReentrantLock();

    public Symbol(long window) {
        this.window = window;
        this.liveTrades = new ArrayDeque<>();
    }


    public double getVWAP(long queryTime) {
        synchronized (this) {
            cleanupLiveTrades(queryTime);
            return this.totalPriceByQuantity.divide(BigDecimal.valueOf(this.totalQuantity)).doubleValue();
        }
    }

    public int getVolume(long queryTime) {
        synchronized (this){
        cleanupLiveTrades(queryTime);
        return this.totalQuantity;
        }
    }

    private void cleanupLiveTrades(long queryTime){
        long expiryTime = queryTime - window;

        while(!liveTrades.isEmpty() && liveTrades.peek().getTimestamp() < expiryTime){
            Trade t = liveTrades.pop();
            totalQuantity -= t.getQuantity();
            totalPriceByQuantity = totalPriceByQuantity.subtract(BigDecimal.valueOf(t.getQuantity()).multiply(t.getPrice()));
        }
    }

    public void addTrade(Trade t) {
        liveTrades.add(t);
        totalQuantity += t.getQuantity();
        totalPriceByQuantity = totalPriceByQuantity.add(BigDecimal.valueOf(t.getQuantity()).multiply(t.getPrice()));
    }
}
