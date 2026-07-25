package com.practice.tradewindowagg;

import java.time.Instant;

public class Trade {

    private final int instrumentId;
    private final double price;
    private final int quantity;
    private final Instant timestamp;

    public Trade(int instrumentId, double price, int quantity, Instant timestamp) {
        this.instrumentId = instrumentId;
        this.price = price;
        this.quantity = quantity;
        this.timestamp = timestamp;
    }

    public int getInstrumentId() {
        return instrumentId;
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
