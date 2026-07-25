package com.cases.orderbook;

import java.util.*;

public class OrderBook {

    private Map<Integer, Order> orders = new HashMap<>();
    private TreeMap<Double, PriceLevel> bidPrices = new TreeMap<>(Comparator.reverseOrder());
    private TreeMap<Double, PriceLevel> askPrices = new TreeMap<>();

        // === Price level queries ===

    // Returns price at given bid level (0 = best bid)
    public double getBidPrice(int level) {
        NavigableSet<Double> bidPricesOrder = bidPrices.descendingKeySet();
        int i = 0;
        for(Double price: bidPricesOrder){
            if(i == level) return price;
            i++;
        }
        return -1;
    }

    // Returns price at given ask level (0 = best ask)
    public double getAskPrice(int level) {
        NavigableSet<Double> askPricesOrdered = askPrices.descendingKeySet();
        int i = 0;
        for(Double price: askPricesOrdered){
            if (i == level) return price;
            i++;
        }
        return -1;
    }

    // Returns total quantity at given bid level
    public int getBidQuantity(int level) {
        NavigableSet<Double> askPricesOrdered = bidPrices.descendingKeySet();
        int i = 0;
        for(Double entry: askPricesOrdered){
            if (i == level){
                return bidPrices.get(entry).getQuantity();
            }
            i++;
        }
        return -1;
    }

    // Returns total quantity at given ask level
    public int getAskQuantity(int level) {
        NavigableSet<Double> askPricesOrdered = askPrices.descendingKeySet();
        int i = 0;
        for(Double entry: askPricesOrdered){
            if (i == level){
                return askPrices.get(entry).getQuantity();
            }
            i++;
        }
        return -1;
    }


    // === Order updates ===

    // Add a new order
    public void onAdd(int orderId, Side side, int quantity, double price, int priority) {
        Order order = new Order(orderId, side, quantity, price, priority);
        orders.put(orderId, order);

        if(side == Side.BUY){
            bidPrices.computeIfAbsent(price, k -> new PriceLevel()).addOrder(order);
        }
        else{
            askPrices.computeIfAbsent(price, k -> new PriceLevel()).addOrder(order);
        }

    }

    // Modify an existing order (qty, price, priority may change)
    public void onChange(int orderId, Side side, int quantity, double price, int priority) {
        onDelete(orderId);
        onAdd(orderId, side, quantity, price, priority);
    }

    // Delete an order
    public void onDelete(int orderId) {
        Order o = orders.get(orderId);
        if(o.getSide() == Side.BUY){
            if(bidPrices.get(o.getPrice()).getOrders() == 0){
                bidPrices.remove(o.getPrice());
            }
        }
        else{
            if(askPrices.get(o.getPrice()).getOrders() == 0){
                askPrices.remove(o.getPrice());
            }
        }
        orders.remove(orderId);
    }

}
