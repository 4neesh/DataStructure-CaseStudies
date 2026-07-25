package com.cases.taskscheduler.v1;

import com.cases.taskscheduler.Order;
import com.cases.taskscheduler.Side;
import com.cases.taskscheduler.State;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

public class ExecutionQueue {

    private ConcurrentHashMap<Integer, Order> orderIdMap = new ConcurrentHashMap<>();
    private ConcurrentHashMap<String, Symbol> symbolMap = new ConcurrentHashMap<>();
    private ConcurrentSkipListMap<Long, Set<Order>> expiryTimeMap = new ConcurrentSkipListMap<>();

    // Submit a new order
    public void submit(int orderId, String symbol, Side side, int quantity,
                       int priority, long submissionTime, long ttlMillis) {
        Order o = new Order(orderId, symbol, side, quantity, priority, submissionTime, ttlMillis);
        orderIdMap.put(orderId, o);
        expiryTimeMap.computeIfAbsent(o.getExpiry(), k -> ConcurrentHashMap.newKeySet()).add(o);
    }

    // Cancel a pending order. No-op if already in a terminal state.
    public void cancel(int orderId) {
        Order o = orderIdMap.get(orderId);
        o.setState(State.CANCELLED);
        Symbol s = symbolMap.get(o.getSymbol());
        s.addToNonOpenOrders(orderId);
        s.updateQuantity(o.getQuantity());
    }

    // Apply a fill to an order. Reduces remaining quantity.
    public void fill(int orderId, int fillQuantity) {
        Order o = orderIdMap.get(orderId);
        Symbol s = symbolMap.get(o.getSymbol());

        if(fillQuantity == o.getQuantity()){
            s.addToNonOpenOrders(o.getOrderId());
            o.setState(State.FILLED);
        }
        o.updateQuantity(fillQuantity);
        s.updateQuantity(fillQuantity);
    }

    // Get the next highest-priority live order for a symbol.
    // Must not return expired, cancelled, or filled orders.
    // Returns null if no live orders exist for the symbol.
    public Order getNext(String symbol, long currentTimeMillis) {
        Symbol s = symbolMap.get(symbol);
        return s.getNext(currentTimeMillis);
    }

    // Total remaining quantity across all live orders for a symbol.
    public int getOpenQuantity(String symbol) {
        return symbolMap.getOrDefault(symbol, new Symbol()).getOpenQuantity();
    }

    // Remove all orders whose TTL has been exceeded as of the given time.
    // Returns the count of orders expired.
    public int purgeExpired(long currentTimeMillis) {
        int expired = 0;
        while(!expiryTimeMap.isEmpty() && expiryTimeMap.firstKey() < currentTimeMillis){
            for(Order o: expiryTimeMap.firstEntry().getValue()){
                o.setState(State.EXPIRED);
                Symbol s = symbolMap.get(o.getSymbol());
                expired++;
                s.updateQuantity(o.getQuantity());
                s.addToNonOpenOrders(o.getOrderId());
            }
            expiryTimeMap.remove(expiryTimeMap.firstKey());
        }
        return expired;
    }
}
