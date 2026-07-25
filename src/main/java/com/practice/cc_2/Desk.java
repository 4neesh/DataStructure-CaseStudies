package com.practice.cc_2;

import java.util.HashMap;
import java.util.Map;

public class Desk {

    Map<String, Position> instrumentToPosition = new HashMap<>();
    private String deskid;

    public Desk(String deskid) {
        this.deskid = deskid;
    }

    public void updatePosition(String instrumentId, int quantity, double averageCost) {
        if(instrumentToPosition.containsKey(instrumentId)){
            Position p = instrumentToPosition.get(instrumentId);
            p.setQuantity(quantity);
            p.setAverageCost(averageCost);
        }
        else{
            Position p = new Position(instrumentId, quantity, averageCost);
            instrumentToPosition.put(instrumentId, p);
        }
    }

    public void closePosition(String instrumentId) {
        instrumentToPosition.remove(instrumentId);
    }

    public Map<String, Position> getInstrumentToPosition() {
        return instrumentToPosition;
    }

    public String getDeskid() {
        return deskid;
    }
}
