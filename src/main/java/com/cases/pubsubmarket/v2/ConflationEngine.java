package com.cases.pubsubmarket.v2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConflationEngine {

    private Map<String, Map<String, Double>> instrumentToFieldValueMap = new HashMap<>();
    private List<MarketUpdate> marketUpdates = new ArrayList<>();
    private Map<String, Integer> consumerSequenceValues = new HashMap<>();

    public void registerConsumer(String consumerId){
        consumerSequenceValues.putIfAbsent(consumerId, instrumentToFieldValueMap.size());
    }

    public Map<String, Double> getSnapshot(String instrument){
        return instrumentToFieldValueMap.get(instrument) == null ? null : instrumentToFieldValueMap.get(instrument);
    }

    public void onUpdate(String instrument, String field, double value, long sequenceNumber) {
        MarketUpdate update = new MarketUpdate(instrument, field, value, sequenceNumber);
        marketUpdates.add(update);
    }

    public Map<String, Map<String, Double>> poll(String consumerId){

        int currentSequence = consumerSequenceValues.get(consumerId);
        //build a snapshot of all missing instr->field
        Map<String, List<String>> instrToFields = new HashMap<>();
        for(int i = currentSequence; i< marketUpdates.size(); i++){
            instrToFields.computeIfAbsent(marketUpdates.get(i).getInstrument(), k -> new ArrayList<>()).add(marketUpdates.get(i).getField());
        }
        Map<String, Map<String, Double>> updates = new HashMap<>();
        for(Map.Entry<String, List<String>> entry: instrToFields.entrySet()){
            for(String field: entry.getValue()){
                double value = instrumentToFieldValueMap.get(entry.getKey()).get(field);
                updates.computeIfAbsent(entry.getKey(), k -> new HashMap<>()).put(field, value);
            }
        }
        return updates;
    }

}
