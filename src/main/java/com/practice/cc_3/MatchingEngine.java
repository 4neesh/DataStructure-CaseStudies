package com.practice.cc_3;
import java.util.*;

public class MatchingEngine {

    TreeMap<Double, PriceLevel> askOrders = new TreeMap<>();
    TreeMap<Double, PriceLevel> bidOrders = new TreeMap<>();
    Map<Long, OrderNode> orderIdToOrder = new HashMap<>();
    LinkedHashMap<Integer, Integer> lru = new LinkedHashMap<>(10, 10, true);

    // Submit a new order; returns list of fills (maybe empty if no match)
    public List<Fill> submitOrder(long orderId, Side side, double price, int quantity, long timestamp) {
        Order order = new Order(orderId, side, price, quantity, timestamp);
        OrderNode node = new OrderNode(order);

        if(side == Side.SELL){
            if(bidOrders.firstKey() <= price){
                //match
                return matchOrder(bidOrders, order);
            }
            else{
                askOrders.computeIfAbsent(price, k -> new PriceLevel()).submitOrder(node);
            }
        }
        else{
            if(askOrders.firstKey() >= price){
                //match
                return matchOrder(askOrders, order);
            }
            else{
                bidOrders.computeIfAbsent(price, k-> new PriceLevel()).submitOrder(node);
            }
        }
        return null;
    }

    private List<Fill> matchOrder(TreeMap<Double, PriceLevel> orders, Order order) {

        int quantity = order.getQuantity();
        List<Fill> filledOrders = new ArrayList<>();

        while(!orders.isEmpty() && quantity > 0 ){

            Order orderMatch = orders.firstEntry().getValue().getHeadNode().getOrder();
            if(orderMatch.getQuantity() <= quantity){
                quantity -= orderMatch.getQuantity();
                filledOrders.add(new Fill(order.getOrderId(), orderMatch.getOrderId(), orderMatch.getPrice(), orderMatch.getQuantity()));
                cancelOrder(orderMatch.getOrderId());
            }
            else{
                //partial fill
                filledOrders.add(new Fill(order.getOrderId(), orderMatch.getOrderId(), orderMatch.getPrice(), quantity));
                orders.firstEntry().getValue().getHeadNode().getOrder().updateQuantity(quantity);
                quantity = 0;
            }
        }

        return filledOrders;
    }

    // Cancel a resting order; returns true if found and removed
    public boolean cancelOrder(long orderId) {
        OrderNode o = orderIdToOrder.get(orderId);
        TreeMap<Double, PriceLevel> orders;
        if(o.getOrder().getSide() == Side.SELL) {
            orders = askOrders;
        }
        else {
            orders = bidOrders;
        }
        double price = o.getOrder().getPrice();

        if(o.getBefore() == null && o.getAfter() == null){
            //node is only order
            orders.remove(price);
        }
        else if (o.getAfter() == null){
            //node is tail
            OrderNode before = o.getBefore();
            orders.get(price).setTailNode(before);
            before.setAfter(null);
        }
        else if(o.getBefore() == null){
            //node is head
            OrderNode after = o.getAfter();
            orders.get(price).setHeadNode(after);
            after.setBefore(null);
        }
        else{
            //node is in middle
            OrderNode before = o.getBefore();
            OrderNode after = o.getAfter();
            before.setAfter(after);
            after.setBefore(before);
        }

        //update quantity for price level
        orders.computeIfPresent(price, (k,v) -> {
            v.updateQuantity(o.getOrder().getQuantity());
            return v;
        });
        orderIdToOrder.remove(orderId);
        return false;
    }

    // Returns the best bid price, or NaN if no bids
    public double getBestBid() {
        return bidOrders.firstKey();
    }

    // Returns the best ask price, or NaN if no asks
    public double getBestAsk() {
        return askOrders.firstKey();
    }

    // Returns total resting quantity at a given price level on the specified side
    public int getQuantityAtPrice(Side side, double price) {
        if(side == Side.SELL){
            return askOrders.get(price).getQuantity();
        }
        else{
            return bidOrders.get(price).getQuantity();
        }
    }
}