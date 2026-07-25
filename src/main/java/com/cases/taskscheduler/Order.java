package com.cases.taskscheduler;

public class Order {
    private int orderId;
    private String symbol;
    private Side side;
    private int quantity;
    private int priority;
    private long subTime;
    private long timeToLive;
    private long expiry;
    private State state;

    public Order(int orderId, String symbol, Side side, int quantity, int priority, long subTime, long timeToLive) {
        this.orderId = orderId;
        this.symbol = symbol;
        this.side = side;
        this.quantity = quantity;
        this.priority = priority;
        this.subTime = subTime;
        this.timeToLive = timeToLive;
        this.expiry = this.subTime + this.timeToLive;
        this.state = State.OPEN;
    }

    public int getOrderId() {
        return orderId;
    }

    public String getSymbol() {
        return symbol;
    }

    public Side getSide() {
        return side;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getPriority() {
        return priority;
    }

    public long getSubTime() {
        return subTime;
    }

    public long getTimeToLive() {
        return timeToLive;
    }

    public long getExpiry() {
        return expiry;
    }

    public boolean isValid(long millis){
        return this.state == State.OPEN;
    }

    public void setState(State state) {
        this.state = state;
    }

    public void updateQuantity(int fillQuantity) {
        this.quantity -= fillQuantity;
    }
}
