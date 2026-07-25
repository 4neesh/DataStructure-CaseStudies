package com.practice.tradewindowagg;

import java.util.ArrayList;
import java.util.List;

public class InstrumentTradeBucket {

    private long totalVolume = 0l;
    private long totalPriceVolume = 0l;
    private List<Trade> trades = new ArrayList<>();

    public void acceptTrade(Trade trade){
        totalVolume += trade.getQuantity();
        totalPriceVolume += (long) (trade.getQuantity() * trade.getPrice());
        for(int i = 0; i< trades.size(); i++){
            if(trades.get(trades.size() - 1 - i).getTimestamp().isBefore(trade.getTimestamp())){
                trades.add(trades.size() - i, trade);
                break;
            }
        }
    }

    public long getTotalVolume() {
        return totalVolume;
    }

    public long getTotalPriceVolume() {
        return totalPriceVolume;
    }

    public List<Trade> getTrades() {
        return trades;
    }
}
