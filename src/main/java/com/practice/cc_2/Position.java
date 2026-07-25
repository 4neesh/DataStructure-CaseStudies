package com.practice.cc_2;

public class Position {

    private String instrumentId;
    private int quantity;
    private double averageCost;

    public Position(String instrumentId, int quantity, double averageCost) {
        this.instrumentId = instrumentId;
        this.quantity = quantity;
        this.averageCost = averageCost;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setAverageCost(double averageCost) {
        this.averageCost = averageCost;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getAverageCost() {
        return averageCost;
    }
}
