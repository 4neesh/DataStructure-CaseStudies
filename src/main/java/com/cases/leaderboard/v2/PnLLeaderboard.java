package com.cases.leaderboard.v2;

import java.util.*;

public class PnLLeaderboard {

    private Map<String, Trader> traderMap = new HashMap<>();
    private Map<String, Set<Trader>> instrumentToTradersMap = new HashMap<>();
    private Map<Long, Fill> fillMap = new HashMap<>();
    private Map<String, Double> instrumentToPrice = new HashMap<>();

    public void recordFill(long fillId, String traderId, String instrument,
                           Side side, int quantity, double price) {

        traderMap.putIfAbsent(traderId, new Trader(traderId));
        Fill fill = new Fill(fillId, traderId, instrument, side, quantity, price);
        fillMap.put(fillId, fill);
        Trader t = traderMap.get(traderId);
        instrumentToTradersMap.computeIfAbsent(instrument, key -> new HashSet<>()).add(t);
        t.recordFill(fill);
    }

    // Update the live market price for an instrument
    public void updateMarketPrice(String instrument, double price) {
        instrumentToPrice.put(instrument, price);
    }

    // Get current total unrealized P&L for a trader
    public double getPnL(String traderId) {
        Trader t = traderMap.get(traderId);
        return t == null? 0.0 : t.getPnl();
    }

    // Get net position for a trader in a specific instrument
    public int getPosition(String traderId, String instrument) {
        Trader t = traderMap.get(traderId);
        return t == null ? 0 : t.getNetPosition(instrument);
    }

    // Get top K traders by total P&L, descending
    public List<String> getTopTraders(int k) {
        TreeMap<Double, List<Trader>> sortedPnlToTradersMap = new TreeMap<>(Comparator.reverseOrder());
        for(Trader t: traderMap.values()){
            Double pnl = t.calculatePnl(instrumentToPrice);
            sortedPnlToTradersMap.computeIfAbsent(pnl, key -> new ArrayList<>()).add(t);
        }
        List<String> traders = new ArrayList<>();
        NavigableSet<Double> descendingPnLs = sortedPnlToTradersMap.descendingKeySet();
        for(Double price: descendingPnLs){
            for(Trader t: sortedPnlToTradersMap.get(price)){
                traders.add(t.getId());
                if(traders.size() == k) return traders;
            }
        }
        return traders;
    }

    // Reverse a previously recorded fill — must correctly unwind position and P&L
    public void bustFill(long fillId) {
        Fill f = fillMap.get(fillId);
        if(f != null) {
            Trader t = traderMap.get(f.getTraderId());
            t.bust(f);
        }
    }
}
