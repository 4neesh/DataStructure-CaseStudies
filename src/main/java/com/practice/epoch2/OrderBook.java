package com.practice.epoch2;

import java.util.*;

public class OrderBook {
    Map<Integer, Order> orderIdToOrder = new HashMap<>();
    List<Double> bidPrices = new ArrayList<>();
    List<Double> askPrices = new ArrayList<>();
    Map<Double, TreeSet<Order>> bidOrders = new HashMap<>();
    Map<Double, TreeSet<Order>> askOrders = new HashMap<>();

    // === Price level queries ===

    // Returns price at given bid level (0 = best bid)
    public double getBidPrice(int level) {
        if(level > bidPrices.size()){
            return -1;
        }
        else{
            return bidPrices.get(level);
        }
    }

    // Returns price at given ask level (0 = best ask)
    public double getAskPrice(int level) {
        if(level > askPrices.size()){
            return -1;
        }
        else{
            return askPrices.get(level);
        }
    }

    // Returns total quantity at given bid level
    public int getBidQuantity(int level) {
        if(level > bidPrices.size()){
            return -1;
        }
        else{
            return bidOrders.get(bidPrices.get(level)).size();
        }
    }

    // Returns total quantity at given ask level
    public int getAskQuantity(int level) {
        if(level > askPrices.size()){
            return -1;
        }
        else{
            return askOrders.get(askPrices.get(level)).size();
        }
    }

    // === Order updates ===

    // Add a new order
    public void onAdd(int orderId, Side side, int quantity, double price, int priority) {

        Order order = new Order(orderId, side, quantity, price, priority);
        orderIdToOrder.put(orderId, order);
        Map<Double, TreeSet<Order>> orders = side.equals(Side.BUY) ? bidOrders : askOrders;
        List<Double> prices = side.equals(Side.BUY) ? bidPrices : askPrices;

        int index = Collections.binarySearch(prices, price);
        if(index < 0){
            index = -index -1;
            prices.add(index, price);
            orders.put(price, new TreeSet<>());
        }
        orders.get(price).add(order);
    }

    // Modify an existing order (qty, price, priority may change)
    public void onChange(int orderId, Side side, int quantity, double price, int priority) {
        onDelete(orderId);
        onAdd(orderId, side, quantity, price, priority);
    }

    // Delete an order
    public void onDelete(int orderId) {
        double price = orderIdToOrder.get(orderId).getPrice();
        Side side = orderIdToOrder.get(orderId).getSide();
        Order o = orderIdToOrder.get(orderId);
        if(side.equals(Side.BUY)){
            if(bidOrders.get(price).size() > 1){
                bidOrders.get(price).remove(o);
            }
            else{
                bidOrders.remove(price);
                bidPrices.remove(price);
            }
        }
        else{
            if(askOrders.get(price).size() > 1){
                askOrders.get(price).remove(o);
            }
            else{
                askOrders.remove(price);
                askPrices.remove(price);
            }
        }
        orderIdToOrder.remove(orderId);
    }
}

class Order implements Comparable<Order> {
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

    @Override
    public int compareTo(Order o) {
        if(o.getPriority() == this.priority){
            return -1;
        }
        else {
            return o.getPriority() - this.priority;
        }
    }
}
enum Side{
    BUY, ASK
}