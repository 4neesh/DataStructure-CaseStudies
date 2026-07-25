package com.practice.cc_5;

import java.util.*;

public class ExecutionEngine {

    private Map<Integer, Order> orderIdToOrder = new HashMap<>();
    private TreeMap<Long, Set<Integer>> expiryTimeToOrder = new TreeMap<>();
    private Map<String, Symbol> symbolMap = new HashMap<>();

    public Order getNext(String symbol, long currentTimeMillis){
        return symbolMap.get(symbol).getNext(currentTimeMillis);
    }

    public void submit(int orderId, String symbol, Side side, int quantity,
                       int priority, long submissionTime, long ttlMillis){

        Order o = new Order(orderId, symbol, side, quantity, priority, submissionTime, ttlMillis);
        orderIdToOrder.put(orderId, o);
        symbolMap.computeIfAbsent(symbol, k -> new Symbol()).addNewOrder(o);
    }

    public int purgeExpired(long currentTimeMillis){
        SortedMap<Long, Set<Integer>> expiredOrders = expiryTimeToOrder.headMap(currentTimeMillis);
        int purged = 0;
        for(Set<Integer> orderIds : expiredOrders.values()){
            for(Integer id: orderIds){
                symbolMap.get(orderIdToOrder.get(id).getSymbol()).updateQuantity(orderIdToOrder.get(id));
                orderIdToOrder.remove(id);
                purged++;
            }
        }
        return purged;
    }

    public int getOpenQuantity(String symbol){
        return symbolMap.get(symbol).getOpenQuantity();
    }

    public void cancel(int orderId){
        Order o = orderIdToOrder.get(orderId);
        o.setState(State.CANCELLED);
        symbolMap.get(o.getSymbol()).updateQuantity(o);
    }
}
