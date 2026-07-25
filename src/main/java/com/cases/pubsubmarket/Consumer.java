package com.cases.pubsubmarket;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class Consumer {

    private String consumerId;
    private AtomicReference<Map<String, Map<String, Double>>> updates = new AtomicReference<>();

    public Consumer(String consumerId) {
        this.consumerId = consumerId;
    }

    public void addUpdate(MarketUpdate update) {
        Map<String, Map<String, Double>> current = updates.get();
        current.computeIfAbsent(update.getInstrument(), k -> new HashMap<>()).put(update.getField(), update.getValue());
        updates.set(current);
    }

    public Map<String, Map<String, Double>> getLatestUpdates() {
        Map<String, Map<String, Double>> result = updates.getAndSet(new HashMap<>());
        return result;
    }
}
