package com.cases.taskscheduler.v2;

import com.cases.taskscheduler.Order;
import com.cases.taskscheduler.Side;
import com.cases.taskscheduler.State;

import java.util.*;

public class ExecutionEngine {

    private Map<Integer, Order> orderIdToOrder = new HashMap<>();
    private Map<String, Integer> symbolToQuantity = new HashMap<>();
    private TreeMap<Long, TreeSet<Order>> timeToOrders = new TreeMap<>();
    private Map<String, PriorityQueue<Integer>> symbolToSortedOrders = new HashMap<>();

    public void submit(int orderId, String symbol, Side side, int quantity,
                       int priority, long submissionTime, long ttlMillis){
        Order o = new Order(orderId, symbol, side, quantity, priority, submissionTime, ttlMillis);
        orderIdToOrder.put(orderId, o);
        timeToOrders.computeIfAbsent(o.getExpiry(), k -> new TreeSet<>()).add(o);
        symbolToQuantity.merge(o.getSymbol(), o.getQuantity(), Integer::sum);
    }


    public void cancel(int orderId){
        orderIdToOrder.get(orderId).setState(State.CANCELLED);
    }
    public void fill(int orderId, int fillQuantity){
        Order o = orderIdToOrder.get(orderId);
        o.updateQuantity(fillQuantity);
        if(o.getQuantity() == 0){
            o.setState(State.FILLED);
        }
    }

    public Order getNext(String symbol, long currentTimeMillis){
        PriorityQueue<Integer> sortedOrderIdsForSymbol = symbolToSortedOrders.get(symbol);

        //pop if the current symbol is not open or is old
        Order currentOrder = orderIdToOrder.get(sortedOrderIdsForSymbol.peek());
        while(currentOrder != null && !currentOrder.isValid(currentTimeMillis)){
            orderIdToOrder.remove(currentOrder.getOrderId());
            sortedOrderIdsForSymbol.poll();
        }
        return currentOrder;
    }

    public int purgeExpired(long currentTimeMillis){

        SortedMap<Long, TreeSet<Order>> purgedOrders = timeToOrders.headMap(currentTimeMillis);
        int expired = 0;
        for(Long time: purgedOrders.keySet()){
            for(Order order: purgedOrders.get(time)){
                order.setState(State.EXPIRED);
                symbolToQuantity.merge(order.getSymbol(), -order.getQuantity(), Integer::sum);
                expired++;
            }
        }
        return expired;
    };


}
