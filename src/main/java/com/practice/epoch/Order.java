package com.practice.epoch;

public final class Order {

    private final double price;
    private final int orderId;
    private final int priority;
    private final int timestamp;
    private final String side;
    public Order(double price, int orderId, int priority, int timestamp, String side) {
        this.price = price;
        this.orderId = orderId;
        this.priority = priority;
        this.timestamp = timestamp;
        this.side = side;
    }

    public double getPrice() {
        return price;
    }

    public int getOrderId() {
        return orderId;
    }

    public int getPriority() {
        return priority;
    }

    public int getTimestamp() {
        return timestamp;
    }

    public String getSide() {
        return side;
    }
}
