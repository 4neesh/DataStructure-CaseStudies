package com.practice.cc_4;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConflationEngine {

    private int consumerId = 0;
    private Map<Integer, Consumer> consumerIdToConsumer = new HashMap<>();
    private Map<Product, Double> fieldToPrice = new HashMap<>();

    // === Consumer management ===

    // Register a new consumer; returns a unique consumerId
    public int registerConsumer() {
        consumerIdToConsumer.put(consumerId++, new Consumer());
        return consumerId-1;
    }

    // Deregister a consumer and clean up its state
    public void deregisterConsumer(int consumerId) {
        this.consumerIdToConsumer.remove(consumerId);
    }

    // === Publishing ===

    // Incoming market data update
    public void onUpdate(String instrumentId, Field field, double value, long sequenceNumber) {
        Product p = new Product(instrumentId, field);
        MarketSnapshot m = new MarketSnapshot(p, value);
        fieldToPrice.put(p, value);
        for(Consumer c: consumerIdToConsumer.values()){
            c.addDirtyData(p, m);
        }
    }


    // === Consumption ===

    // Retrieve all updates since last poll for this consumer
    // Returns list of (instrumentId, field, value) triples
    public List<MarketSnapshot> poll(int consumerId) {
        Consumer c = consumerIdToConsumer.get(consumerId);
        return c.getAndResetDirtyData();
    }

    // Get the latest value for a specific instrument/field
    public double getLatest(String instrumentId, Field field) {
        Product f = new Product(instrumentId, field);
        return fieldToPrice.getOrDefault(f, 0d);
    }
}
