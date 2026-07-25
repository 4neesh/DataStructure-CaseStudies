package com.practice.cc_3;

public class OrderNode {

    private OrderNode before;
    private OrderNode after;
    private Order order;

    public OrderNode(Order order) {
        this.order = order;
    }

    public OrderNode getBefore() {
        return before;
    }

    public void setBefore(OrderNode before) {
        this.before = before;
    }

    public OrderNode getAfter() {
        return after;
    }

    public void setAfter(OrderNode after) {
        this.after = after;
    }

    public Order getOrder() {
        return order;
    }
}
