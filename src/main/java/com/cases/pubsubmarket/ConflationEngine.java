package com.cases.pubsubmarket;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ConflationEngine {

    private ConcurrentHashMap<String, Consumer> consumerIdMap = new ConcurrentHashMap<>();
    private Map<String, Map<String, Double>> instrumentFieldValueMap = new HashMap<>();
    private List<Partition> partitionSet = new ArrayList<>();
    private static final Integer PARTITIONS = 8;

    public ConflationEngine(){
        for(int i = 0; i<PARTITIONS; i++){
            partitionSet.add(new Partition());
        }
    }

    // Called on the producer thread: ingest a market data update
    public void onUpdate(String instrument, String field, double value, long sequenceNumber) {
        MarketUpdate update = new MarketUpdate(instrument, field, value);
        for(Partition p : partitionSet){
            p.enqueueUpdate(update);
        }
        instrumentFieldValueMap.computeIfAbsent(instrument, k -> new HashMap<>()).put(field, value);
    }

    // Register a new consumer (may be called at any time)
    public void registerConsumer(String consumerId) {
        int partitionNumber = consumerId.hashCode() % PARTITIONS;
        Consumer c = new Consumer(consumerId);
        partitionSet.get(partitionNumber).addConsumer(c);
        consumerIdMap.put(consumerId, c);
    }

    // Called on a consumer's thread: get all changes since this consumer's last poll
    // Returns: instrument → (field → latest value) for all changed fields
    public Map<String, Map<String, Double>> poll(String consumerId) {
        Consumer c = consumerIdMap.get(consumerId);
        return c.getLatestUpdates();
    }

    // Full current snapshot for an instrument (all known fields)
    public Map<String, Double> getSnapshot(String instrument) {
        return instrumentFieldValueMap.getOrDefault(instrument, null);
    }
}
