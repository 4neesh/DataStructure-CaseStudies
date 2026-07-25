package com.practice.epoch;

import java.util.*;

public class OrderBook {

    private final Map<Integer, Order> idToOrder;
    private final TreeMap<Double, OrderLevel> bidPriceToOrderLevel;
    private final TreeMap<Double, OrderLevel> askPriceToOrderLevel;

    public OrderBook(Map<Integer, Order> idToOrder) {
        this.idToOrder = idToOrder;
        this.bidPriceToOrderLevel = new TreeMap<>();
        this.askPriceToOrderLevel = new TreeMap<>(Comparator.reverseOrder());
    }

    public void onAdd(Order order){
        idToOrder.put(order.getOrderId(), order);
        OrderLevel ol = bidPriceToOrderLevel.computeIfAbsent(order.getPrice(), k -> new OrderLevel(order.getPrice()));
        ol.addOrder(order);
    }

    public void onUpdate(int orderId, Order order){
        idToOrder.put(orderId, order);
        if(order.getSide() == "Buy") {
            OrderLevel ol = bidPriceToOrderLevel.get(order.getPrice());
        }
        else{
            OrderLevel ol = askPriceToOrderLevel.get(order.getPrice());
        }

    }
    public void onDelete(int orderId){

        Order a = this.idToOrder.get(orderId);
        OrderLevel ol = bidPriceToOrderLevel.get(a.getPrice());
        this.idToOrder.remove(orderId);
        ol.deleteOrder(orderId);
    }

    public int getBuyQuantity(int priceLevel){
        int i = 0;
        for(OrderLevel ol: bidPriceToOrderLevel.values()){
            if(i == priceLevel){
                return ol.getQuantity();
            }
            i++;
        }
        return -1;
    }
    public int getSellQuantity(int priceLevel){
        int i = 0;
        for(OrderLevel ol: askPriceToOrderLevel.values()){
            if(i == priceLevel){
                return ol.getQuantity();
            }
            i++;
        }
        return -1;
    }
    public double getBuyPrice(int priceLevel){
        int i = 0;
        for(OrderLevel ol: bidPriceToOrderLevel.values()){
            if(i == priceLevel){
                return ol.getPrice();
            }
            i++;
        }
        return -1;
    }
    public double getSellPrice(int priceLevel){
        int i = 0;
        for(OrderLevel ol: askPriceToOrderLevel.values()){
            if(i == priceLevel){
                return ol.getPrice();
            }
            i++;
        }
        return -1;
    }

}
