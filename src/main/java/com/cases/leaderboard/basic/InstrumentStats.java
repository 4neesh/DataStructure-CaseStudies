package com.cases.leaderboard.basic;

public class InstrumentStats {

    private int quantity;
    private double averageCostBasis;
    private int pnl;
    private double currentMarketPrice;
    private int totalPositon;

    public InstrumentStats(int quantity, double averageCostBasis) {
        this.quantity = quantity;
        this.averageCostBasis = averageCostBasis;
        this.pnl = 0;
        this.currentMarketPrice = averageCostBasis;
        this.totalPositon = 0;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getPnl() {
        return pnl;
    }

    public void updateQuantity(int quantity) {
        this.quantity += quantity;
    }

    private void updatePnl() {
        this.pnl = (int) (this.quantity * (this.averageCostBasis - this.currentMarketPrice));
    }

    public void setCurrentMarketPrice(double currentMarketPrice) {
        this.currentMarketPrice = currentMarketPrice;
        this.updatePnl();
    }

    public void updateTotalPosition(int totalPositon) {
        this.totalPositon += totalPositon;
        this.averageCostBasis = this.totalPositon / this.quantity;
    }

    public void recalculateAverageCostBasis() {
        this.averageCostBasis = this.totalPositon / this.quantity;
    }

    public int updatePnlAndGetDif(){
        int priorPnl = this.pnl;
        this.updatePnl();
        return this.pnl - priorPnl;
    }

}
