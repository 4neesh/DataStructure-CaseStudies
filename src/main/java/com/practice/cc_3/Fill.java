package com.practice.cc_3;

public class Fill {
    long aggressorOrderId;
    long restingOrderId;
    double price;
    int quantity;

    public Fill(long aggressorOrderId, long restingOrderId, double price, int quantity) {
        this.aggressorOrderId = aggressorOrderId;
        this.restingOrderId = restingOrderId;
        this.price = price;
        this.quantity = quantity;
    }
}
