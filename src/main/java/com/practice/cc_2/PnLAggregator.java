package com.practice.cc_2;

import java.util.*;

public class PnLAggregator {

    private Map<String, Double> instrumentToPrice = new HashMap<>();
    private Map<String, Desk> deskIdToDesk = new HashMap<>();
    private TreeSet<Desk> topDesks = new TreeSet<>();
    // === Position management ===

    // Add or update a position
    public void onPositionUpdate(String instrumentId, String deskId, int quantity, double averageCost) {
        Desk d = deskIdToDesk.computeIfAbsent(deskId, Desk::new);
        d.updatePosition(instrumentId, quantity, averageCost);
    }

    // Remove a position entirely
    public void onPositionClose(String instrumentId, String deskId) {
        Desk d = deskIdToDesk.get(deskId);
        d.closePosition(instrumentId);
    }


    // === Market data ===

    // Update the latest market price for an instrument
    public void onMarketTick(String instrumentId, double marketPrice) {
        instrumentToPrice.put(instrumentId, marketPrice);
    }


    // === Queries ===

    // Unrealized P&L for a specific instrument on a specific desk
    public double getPnl(String instrumentId, String deskId) {
        Desk d = deskIdToDesk.get(deskId);
        Position p = d.getInstrumentToPosition().get(instrumentId);
        Double marketPrice = instrumentToPrice.get(instrumentId);

        return p.getQuantity() * (marketPrice - p.getAverageCost());
    }

    // Total P&L for a desk
    public double getDeskPnl(String deskId) {
        Desk d = deskIdToDesk.get(deskId);
        double deskPnl = 0d;
        for(String instrument: d.getInstrumentToPosition().keySet()){
            deskPnl += getPnl(instrument, deskId);
        }
        return deskPnl;
    }

    // Firm-wide total P&L
    public double getFirmPnl() {
        double firmPnl = 0d;
        for(String deskId: deskIdToDesk.keySet()){
            firmPnl += getDeskPnl(deskId);
        }
        return firmPnl;
    }

    // Top N desks by absolute P&L (descending)
    public List<String> getTopDesks(int n) {
        List<String> result = new ArrayList<>();
        Iterator<Desk> sortedDesks =  topDesks.descendingSet().iterator();
        while(result.size() < n && sortedDesks.hasNext()){
            result.add(sortedDesks.next().getDeskid());
        }
        return result;
    }
}