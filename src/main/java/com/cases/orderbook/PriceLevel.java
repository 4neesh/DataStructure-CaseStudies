package com.cases.orderbook;

import java.util.TreeSet;

public class PriceLevel {

    private int quantity;
    private TreeSet<Order> orders = new TreeSet<>();
    public int getQuantity() {
        return quantity;
    }

    public void addOrder(Order order){
        this.quantity += order.getQuantity();
        orders.add(order);
    }

    public void removeOrder(Order order){
        this.quantity -= order.getQuantity();
        orders.remove(order);
    }

    public int getOrders(){
        return orders.size();
    }
}
