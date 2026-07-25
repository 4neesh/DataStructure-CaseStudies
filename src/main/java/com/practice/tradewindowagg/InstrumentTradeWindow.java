package com.practice.tradewindowagg;

import java.time.Instant;
import java.util.*;

public class InstrumentTradeWindow {

    private TreeMap<Long, InstrumentTradeBucket> timestampToBucket = new TreeMap<>();
    private long totalVolume = 0;
    private long totalPriceVolume = 0;
    private Instant latestPriceTime = Instant.MIN;
    private double latestPrice = 0;
    private final long CUTOFF = 60;

    public void acceptTrade(Trade trade){
        this.totalVolume += trade.getQuantity();
        this.totalPriceVolume += (long) (trade.getQuantity() * trade.getPrice());
        if(this.latestPriceTime.isBefore(trade.getTimestamp())){
            this.latestPriceTime = trade.getTimestamp();
            this.latestPrice = trade.getPrice();
        }
        this.timestampToBucket.computeIfAbsent(trade.getTimestamp().getEpochSecond(), k -> new InstrumentTradeBucket()).acceptTrade(trade);
    }

    public double getLatestPrice(){
        if(this.latestPriceTime.isAfter(Instant.now().minusSeconds(CUTOFF))){
            return this.latestPrice;
        }
        return -1;
    }

    public long getTotalVolume(){
        this.cleanupTrades(Instant.now().minusSeconds(CUTOFF).getEpochSecond());
        return this.totalVolume;
    }

    public double getVWAP(){
        this.cleanupTrades(Instant.now().minusSeconds(CUTOFF).getEpochSecond());
        return (double) this.totalPriceVolume / this.totalVolume;
    }

    public List<Trade> getLatestTrades(int count){
        this.cleanupTrades(Instant.now().minusSeconds(CUTOFF).getEpochSecond());
        List<Trade> result = new ArrayList<>();
        int added = 0;
        for(var entry: timestampToBucket.descendingMap().entrySet()){
            for(Trade trade: entry.getValue().getTrades()){
                result.add(trade);
                added++;
                if(added == count) break;
            }
        }

        return result;
    }
    private void cleanupTrades(long timestamp){
        Collection<InstrumentTradeBucket> old = timestampToBucket.headMap(timestamp).values();
        for(InstrumentTradeBucket bucket: old){
            this.totalVolume -= bucket.getTotalVolume();
            this.totalPriceVolume -= bucket.getTotalPriceVolume();
        }
        old.clear();
    }
}
