package com.cases.leaderboard.v2;


import java.util.HashMap;
import java.util.Map;

public class Trader {

    private String traderId;
    private Map<String, TraderInstrDetails> instrumentDetails = new HashMap<>();

    public Trader(String traderId) {
        this.traderId = traderId;
    }


    public double getPnl() {
        double totalPnl = 0d;
        for(TraderInstrDetails details: instrumentDetails.values()){
            totalPnl += details.getUnrealisedPnl();
        }
        return totalPnl;
    }

    public int getNetPosition(String instrument) {
        TraderInstrDetails details = instrumentDetails.get(instrument);
        return details == null ? 0 : instrumentDetails.get(instrument).getNetPosition();
    }

    public void bust(Fill f) {
        TraderInstrDetails details = instrumentDetails.get(f.getInstrument());
        if(details != null){
            details.bust(f);
        }
    }

    public Double calculatePnl(Map<String, Double> instrumentToPrice) {

    }

    public String getId() {
        return this.traderId;
    }

    public void recordFill(Fill fill) {
        instrumentDetails.computeIfAbsent(fill.getInstrument(), f -> new TraderInstrDetails()).addFill(fill);
    }
}
