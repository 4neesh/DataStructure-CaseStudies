package com.cases.leaderboard.basic;

public class Fill {

    private long fillId;
    private String trader;
    private String instrument;
    private Side side;
    private int quantity;
    private double price;

    public Fill(long fillId,String trader, String instrument, Side side, int quantity, double price) {
        this.fillId = fillId;
        this.trader = trader;
        this.instrument = instrument;
        this.side = side;
        this.quantity = quantity;
        this.price = price;
    }

    public String getTrader() {
        return trader;
    }

    public String getInstrument() {
        return instrument;
    }

    public Side getSide() {
        return side;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getPrice() {
        return price;
    }
}
