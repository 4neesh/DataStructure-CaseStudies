package com.practice.epoch;

import java.util.LinkedList;
import java.util.ListIterator;

public class OrderLevel {

    private double price;
    private int quantity;
    private LinkedList<Order> orderBook;

    public OrderLevel(double price) {
        this.price = price;
        this.quantity = 0;
        this.orderBook = new LinkedList<>();
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public LinkedList<Order> getOrderBook() {
        return orderBook;
    }

    public void addOrder(Order order) {
        ListIterator<Order> li = orderBook.listIterator();
        while (li.hasNext()) {
            Order o = li.next();

            if (o.getPriority() < order.getPriority() || o.getPriority() == order.getPriority() && o.getTimestamp() > order.getTimestamp()) {
                li.previous();
                li.add(order);
                return;
            }
        }
        orderBook.addLast(order);
    }

    public Order getOrder(int orderId){
        ListIterator<Order> li = orderBook.listIterator();
        while(li.hasNext()){
            Order o = li.next();
            if(o.getOrderId() == orderId){
                return o;
            }
        }
        return null;
    }

    public void deleteOrder(int orderId){
        orderBook.removeIf(o -> o.getOrderId() == orderId);
    }

    public void updateOrder(Order order) {
        ListIterator<Order> it = orderBook.listIterator();

        while (it.hasNext()) {
            Order existing = it.next();

            if (existing.getOrderId() == order.getOrderId()) {
                // update fields
                it.set(order);
                return;
            }
        }
    }
}
