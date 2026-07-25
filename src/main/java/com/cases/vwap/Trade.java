package com.cases.vwap;

import java.math.BigDecimal;

public final class Trade {

    private final String symbol;
    private final BigDecimal price;
    private final int quantity;
    private final long timestamp;

    public Trade(String symbol, BigDecimal price, int quantity, long timestamp) {
        this.symbol = symbol;
        this.price = price;
        this.quantity = quantity;
        this.timestamp = timestamp;
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
