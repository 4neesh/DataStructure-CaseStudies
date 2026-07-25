package com.practice.cc_3;


public class PriceLevel {

    private OrderNode headNode;
    private OrderNode tailNode;
    private double price;
    private int quantity;

    public OrderNode getHeadNode() {
        return headNode;
    }

    public void setHeadNode(OrderNode headNode) {
        this.headNode = headNode;
    }

    public OrderNode getTailNode() {
        return tailNode;
    }

    public void setTailNode(OrderNode tailNode) {
        this.tailNode = tailNode;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void updateQuantity(int quantity) {
        this.quantity -= quantity;
    }

    public double getPrice() {
        return price;
    }

    public void submitOrder(OrderNode order){

        if(headNode == null && tailNode == null){
            headNode = order;
            tailNode = order;
            return;
        }
        if(headNode == null){
            headNode = order;
        }
        if(tailNode == null){
            tailNode = order;
        }
        tailNode.setAfter(order);
        this.tailNode = order;
    }
}
