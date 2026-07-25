package com.cases.pubsubmarket.v2;

public final class MarketUpdate {

    private final String instrument;
    private final String field;
    private final double value;
    private final long sequence;

    public MarketUpdate(String instrument, String field, double value, long sequence) {
        this.instrument = instrument;
        this.field = field;
        this.value = value;
        this.sequence = sequence;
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

    public long getSequence() {
        return sequence;
    }
}
