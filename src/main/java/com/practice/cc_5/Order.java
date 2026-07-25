package com.practice.cc_5;

import java.util.Comparator;

public class Order {

    private int id;
    private String symbol;
    private Side side;
    private int quantity;
    private double price;
    private State state;
    private long timestamp;
    private long timeToLive;
    private long expiryTime;
    private int priority;

    public static final Comparator<Order> COMPARATOR = new Comparator<Order>() {
        @Override
        public int compare(Order o1, Order o2) {
            int priorityCompare = Integer.compare(o1.priority, o2.priority);
            if(priorityCompare != 0){
                return priorityCompare;
            }
            int expiryCompare = Long.compare(o1.expiryTime, o2.expiryTime);
            if(expiryCompare !=0){
                return expiryCompare;
            }
            else return Integer.compare(o1.id, o2.id);
        }
    };
    public Order(int id, String symbol, Side side, int quantity, double price, long timestamp, long timeToLive) {
        this.id = id;
        this.symbol = symbol;
        this.side = side;
        this.quantity = quantity;
        this.price = price;
        this.state = State.OPEN;
        this.timestamp = timestamp;
        this.timeToLive = timeToLive;
        this.expiryTime = timestamp + timeToLive;
    }


    public long getTimeToLive() {
        return timeToLive;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public State getState() {
        return state;
    }

    public double getPrice() {
        return price;
    }

    public boolean isOpen() {
        return this.state.equals(State.OPEN);
    }

    public int getQuantity() {
        return quantity;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setState(State state) {
        this.state = state;
    }
}
