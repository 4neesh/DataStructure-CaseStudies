package com.practice.cc_4;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public class Consumer {

    private AtomicReference<ConcurrentHashMap<Product, MarketSnapshot>> dirtyData = new AtomicReference<>();

    public Consumer() {
        ConcurrentHashMap<Product, MarketSnapshot> dirtyDataMap = new ConcurrentHashMap<>();
        dirtyData.set(dirtyDataMap);
    }

    public void addDirtyData(Product product, MarketSnapshot snapshot){
        this.dirtyData.get().put(product, snapshot);
    }

    public List<MarketSnapshot> getAndResetDirtyData() {
        
        return dirtyData.getAndSet(new ConcurrentHashMap<>()).values().stream().toList();
    }
}
