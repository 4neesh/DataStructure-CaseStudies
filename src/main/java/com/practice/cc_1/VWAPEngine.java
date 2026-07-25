package com.practice.cc_1;

import java.util.HashMap;
import java.util.Map;

public class VWAPEngine {

    Map<String, Symbol> symbolToSymbolState = new HashMap<>();

    // Register a symbol with its window duration in milliseconds
    public void addSymbol(String symbol, long windowMs){
        Symbol s = new Symbol(windowMs);
        symbolToSymbolState.putIfAbsent(symbol, s);
    }

    // Ingest a new trade
    public void onTrade(String symbol, double price, int quantity, long timestamp){
        if(symbolToSymbolState.containsKey(symbol)){
            Symbol s = symbolToSymbolState.get(symbol);
            s.lock.lock();
            s.addTrade(symbol, price, quantity, timestamp);
            s.lock.unlock();
        }
    }

    // Return the current VWAP for the symbol at the given query time
    public double getVWAP(String symbol, long queryTime){
        if(symbolToSymbolState.containsKey(symbol)){
            Symbol s = symbolToSymbolState.get(symbol);
            try {
                s.lock.lock();
                return symbolToSymbolState.get(symbol).getVWAP(queryTime);
            }
            finally {
                s.lock.unlock();
            }
        }
        return -1;
    }

    // Return the total volume in the current window
    public int getWindowVolume(String symbol, long queryTime){
        if(symbolToSymbolState.containsKey(symbol)){
            Symbol s = symbolToSymbolState.get(symbol);
            try {
                s.lock.lock();
                return symbolToSymbolState.get(symbol).getTotalVolume(queryTime);
            }
            finally {
                s.lock.unlock();
            }
        }
        return -1;
    }
}
