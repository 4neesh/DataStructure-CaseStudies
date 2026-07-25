package com.practice.cc_3;

public final class Order implements Comparable<Order>{

    private final long orderId;
    private final Side side;
    private final double price;
    private int quantity;
    private final long timestamp;

    public Order(long orderId, Side side, double price, int quantity, long timestamp) {
        this.orderId = orderId;
        this.side = side;
        this.price = price;
        this.quantity = quantity;
        this.timestamp = timestamp;
    }

    public long getOrderId() {
        return orderId;
    }

    public Side getSide() {
        return side;
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void updateQuantity(int amount){
        this.quantity -= amount;
    }
    @Override
    public int compareTo(Order o) {
        return (int)this.price - (int)o.getPrice();
    }
}
