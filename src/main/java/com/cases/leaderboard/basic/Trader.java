package com.cases.leaderboard.basic;

import java.util.Map;

public class Trader {

    private String traderId;
    private int currentPnl;
    private Map<String, InstrumentStats> instrumentToStats;

    public Trader(String traderId) {
        this.traderId = traderId;
    }

    public void bustFill(Fill fill){
        int position = fill.getQuantity() * (int)fill.getPrice();
        InstrumentStats stats = instrumentToStats.get(fill.getInstrument());
        if(fill.getSide().equals(Side.BUY)){
            stats.updateTotalPosition(-position);
        }
        else{
            stats.updateTotalPosition(position);
        }
        stats.recalculateAverageCostBasis();
        this.updatePnl(stats.updatePnlAndGetDif());
    }
    public void recordFill(Fill fill){
        if(instrumentToStats.containsKey(fill.getInstrument())){
            InstrumentStats stats = instrumentToStats.get(fill.getInstrument());
            stats.updateQuantity(fill.getSide() == Side.BUY ? fill.getQuantity() : -fill.getQuantity());
            int position = fill.getQuantity() * (int)fill.getPrice();
            if(fill.getSide().equals(Side.BUY)){
                stats.updateTotalPosition(position);
            }
            else{
                stats.updateTotalPosition(-position);
            }
            stats.recalculateAverageCostBasis();
            this.updatePnl(stats.updatePnlAndGetDif());
        }
        else{
            instrumentToStats.computeIfAbsent(fill.getInstrument(), k -> new InstrumentStats(fill.getQuantity(), fill.getPrice()));
        }
    }
    public void updatePnl(String instrument, double currentMarketPrice){
        InstrumentStats stats = instrumentToStats.get(instrument);
        stats.setCurrentMarketPrice(currentMarketPrice);
    }

    public int getPosition(String instrument) {
        return this.instrumentToStats.get(instrument).getPnl();
    }

    public String getTraderId() {
        return traderId;
    }

    public int getCurrentPnl(){
        return this.currentPnl;
    }

    private void updatePnl(int dif){
        this.currentPnl += dif;
    }
}
