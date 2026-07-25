package com.cases.pubsubmarket;

public class MarketUpdate {

    private String instrument;
    private String field;
    private double value;

    public MarketUpdate(String instrument, String field, double value) {
        this.instrument = instrument;
        this.field = field;
        this.value = value;
    }

    public String getInstrument() {
        return instrument;
    }

    public String getField() {
        return field;
    }

    public double getValue() {
        return value;
    }
}
