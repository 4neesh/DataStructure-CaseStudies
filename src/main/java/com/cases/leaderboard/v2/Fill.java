package com.cases.leaderboard.v2;

public final class Fill {

    private final long id;
    private final String traderId;
    private final String instrument;
    private final Side side;
    private final int quantity;
    private final double price;

    public Fill(long id, String traderId, String instrument, Side side, int quantity, double price) {
        this.id = id;
        this.traderId = traderId;
        this.instrument = instrument;
        this.side = side;
        this.quantity = quantity;
        this.price = price;
    }

    public Long getId() {
        return id;
    }

    public String getTraderId() {
        return traderId;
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
