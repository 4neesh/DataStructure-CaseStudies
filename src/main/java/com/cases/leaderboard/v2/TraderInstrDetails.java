package com.cases.leaderboard.v2;

import java.util.ArrayList;
import java.util.List;

public class TraderInstrDetails {

    private final List<Fill> fillsForInstrument = new ArrayList<>();
    private int quantity;
    private double averageCostBasis;
    private double priceByQuantity;


    public void addFill(Fill fill) {

        fillsForInstrument.add(fill);
        int fillQuantity = fill.getSide().equals(Side.BUY) ? fill.getQuantity() : -fill.getQuantity();
        if((quantity > 0 && fillQuantity < 0 && quantity + fillQuantity < 0) || (quantity < 0 && fillQuantity > 0 && quantity + fillQuantity > 0)){
            priceByQuantity = quantity * fill.getPrice();
        }
        else {
            priceByQuantity += (fillQuantity * fill.getPrice());
        }
        quantity += fillQuantity;
        averageCostBasis = priceByQuantity / quantity;
    }

    public double getUnrealisedPnl(){
        return quantity * averageCostBasis;
    }

    public int getNetPosition() {
        return this.quantity;
    }

    public void bust(Fill f) {
        int quantity = 0;
        double averageCostBasis = 0d;
        double priceByQuantity = 0d;
        int index = 0;

        for(int i = 0; i< fillsForInstrument.size(); i++){
            if(fillsForInstrument.get(i) != f){
                Fill fillIt = fillsForInstrument.get(i);
                quantity = fillIt.getQuantity();
                priceByQuantity += quantity * fillIt.getPrice();
                averageCostBasis = priceByQuantity / quantity;
            }
            else{
                index = i;
            }
        }

        this.fillsForInstrument.remove(index);
        this.quantity = quantity;
        this.averageCostBasis = averageCostBasis;
        this.priceByQuantity = priceByQuantity;
    }
}
