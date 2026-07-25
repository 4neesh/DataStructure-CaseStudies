package com.practice.cc_1;

import java.util.ArrayDeque;
import java.util.concurrent.locks.ReentrantLock;

public class Symbol {

    private int totalVolume;
    private double totalPriceVolume;
    private long window;
    private ArrayDeque<Trade> trades = new ArrayDeque<>();

    public Symbol(long window) {
        this.window = window;
    }

    public void addTrade(String symbol, double price, int quantity, long timestamp){
        Trade t = new Trade(symbol, price, quantity, timestamp);
        trades.add(t);
        totalVolume += quantity;
        totalPriceVolume += (quantity * price);
    }

    public double getVWAP(long timestamp){
        clearTrades(timestamp - window);
        if(trades.isEmpty()){
            return Double.NaN;
        }
        return totalVolume / totalPriceVolume;
    }

    public int getTotalVolume(long timestamp){
        clearTrades(timestamp - window);
        return totalVolume;
    }

    private void clearTrades(long timestamp){
        while(!trades.isEmpty() && trades.peek().getTimestamp() <= timestamp){
            Trade t = trades.pollFirst();
            totalVolume -= t.getQuantity();
            totalPriceVolume -= t.getQuantity() * t.getPrice();
        }
    }

    public ReentrantLock lock = new ReentrantLock();
}
