package com.cases.leaderboard.basic;

import java.util.*;

public class PnlLeaderboard {

    private Map<String, Trader> traderIdToTrader = new HashMap<>();
    private TreeMap<Double, Trader> pnlToTraders = new TreeMap<>(Comparator.reverseOrder());
    private Map<Integer, Fill> fillIdMap = new HashMap<>();
    private Map<String, List<Trader>> instrumentToTraders = new HashMap<>();

    // Record a new trade execution
    public void recordFill(long fillId, String traderId, String instrument,
                           Side side, int quantity, double price) {

        Fill fill = new Fill(fillId, traderId, instrument, side, quantity, price);
        Trader t = traderIdToTrader.computeIfAbsent(traderId, k -> new Trader(k));
        t.recordFill(fill);
    }

    // Update the live market price for an instrument
    public void updateMarketPrice(String instrument, double price) {
        List<Trader> traders = instrumentToTraders.get(instrument);
        for(Trader t: traders){
            t.updatePnl(instrument, price);
        }
    }

    // Get current total unrealized P&L for a trader
    public double getPnL(String traderId) {
        return traderIdToTrader.get(traderId).getCurrentPnl();
    }

    // Get net position for a trader in a specific instrument
    public int getPosition(String traderId, String instrument) {
        return traderIdToTrader.get(traderId).getPosition(instrument);
    }

    // Get top K traders by total P&L, descending
    public List<String> getTopTraders(int k) {
        List<String> traders = new ArrayList<>();
        NavigableSet<Double> pnlSet = pnlToTraders.descendingKeySet();

        for(int i = 0; i < k; i++){
            traders.add(pnlToTraders.get(pnlSet.pollFirst()).getTraderId());
        }

        return traders;
    }

    // Reverse a previously recorded fill — must correctly unwind position and P&L
    public void bustFill(long fillId) {
        Trader f = traderIdToTrader.get(fillIdMap.get(fillId).getTrader());
        f.bustFill(fillIdMap.get(fillId));
    }
}
