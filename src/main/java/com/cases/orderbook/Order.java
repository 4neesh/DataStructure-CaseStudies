package com.cases.orderbook;

public class Order implements Comparable<Order> {

    private int orderId;
    private Side side;
    private int quantity;
    private double price;
    private int priority;

    public Order(int orderId, Side side, int quantity, double price, int priority) {
        this.orderId = orderId;
        this.side = side;
        this.quantity = quantity;
        this.price = price;
        this.priority = priority;
    }

    @Override
    public int compareTo(Order o) {
        //smallest first
        int priorityCompare = Integer.compare(this.priority, o.priority);
        if(priorityCompare !=0){
            return priorityCompare;
        }
        //else swap
        return 1;
    }

    public int getOrderId() {
        return orderId;
    }

    public Side getSide() {
        return side;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getPrice() {
        return price;
    }

    public int getPriority() {
        return priority;
    }
}
