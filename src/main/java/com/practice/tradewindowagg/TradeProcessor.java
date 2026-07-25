package com.practice.tradewindowagg;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TradeProcessor {

    private final Map<Integer, InstrumentTradeWindow> instrumentToTradeWindow = new HashMap<>();

    public void processTrade(Trade trade){
        instrumentToTradeWindow.putIfAbsent(trade.getInstrumentId(), new InstrumentTradeWindow());
        instrumentToTradeWindow.get(trade.getInstrumentId()).acceptTrade(trade);
    }

    public long getVolumeForInstrument(int instrument){
        return instrumentToTradeWindow.get(instrument).getTotalVolume();
    }

    public double getVWAPForInstrument(int instrument){
        return instrumentToTradeWindow.get(instrument).getVWAP();
    }

    public double getLatestPriceForInstrument(int instrument){
        return instrumentToTradeWindow.get(instrument).getLatestPrice();
    }

    public List<Trade> getNTradesForInstrument(int instrument, int n){
        return instrumentToTradeWindow.get(instrument).getLatestTrades(n);

    }
}
