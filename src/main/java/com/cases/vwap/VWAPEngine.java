package com.cases.vwap;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class VWAPEngine {

    private ConcurrentHashMap<String, Symbol> symbolMap = new ConcurrentHashMap<>();

    // Register a symbol with its window duration in milliseconds
    public void addSymbol(String symbol, long windowMs) {
        symbolMap.computeIfAbsent(symbol, k -> new Symbol(windowMs));
    }

    // Ingest a new trade
    public void onTrade(String symbol, BigDecimal price, int quantity, long timestamp) {
        if(symbolMap.containsKey(symbol)){
            Trade t = new Trade(symbol, price, quantity, timestamp);
            symbolMap.get(symbol).addTrade(t);
        }
    }

    // Return the current VWAP for the symbol at the given query time
    public double getVWAP(String symbol, long queryTime) {
        Symbol symbol1 = symbolMap.get(symbol);
        return symbol1 == null ? 0.0 : symbol1.getVWAP(queryTime);
    }

    // Return the total volume in the current window
    public int getWindowVolume(String symbol, long queryTime) {
        Symbol symbol1 = symbolMap.get(symbol);
        return symbol1 == null ? 0 : symbol1.getVolume(queryTime);
    }
}
