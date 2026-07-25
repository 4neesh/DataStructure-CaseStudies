package com.cases.pubsubmarket;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RingBuffer<K, V> {

    private final Integer SIZE = 100;
    private final K[] buffer = (K[]) new Object[SIZE];
    private final AtomicInteger sequenceNumber = new AtomicInteger();

    public void add(K item){
        int index = sequenceNumber.intValue() % SIZE;
        this.buffer[index] = item;
        sequenceNumber.incrementAndGet();
    }

    public List<K> get(int currentSequence){
        currentSequence = Math.max(currentSequence, sequenceNumber.intValue() - SIZE);
        List<K> result = new ArrayList<>();
        for(int i = currentSequence; i<sequenceNumber.intValue(); i++){
            int index = i % SIZE;
            result.add(buffer[index]);
        }
        return result;
    }
}
