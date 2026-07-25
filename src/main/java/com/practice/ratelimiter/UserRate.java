package com.practice.ratelimiter;

import java.time.Instant;
import java.util.Collection;
import java.util.TreeMap;

public class UserRate {

    private final int rate;
    private final long windowMilliSeconds;
    private final TreeMap<Long, Long> millisecondCounter;
    private long requestCountInWindow;

    public UserRate(int rate, long windowMilliSeconds) {
        this.rate = rate;
        this.windowMilliSeconds = windowMilliSeconds;
        this.millisecondCounter = new TreeMap<>();
        this.requestCountInWindow = 0;
    }

    public boolean allowRequest(long epochMilli){
        if(epochMilli < Instant.now().toEpochMilli() - windowMilliSeconds){
            return false;
        }
        Collection<Long> old = millisecondCounter.headMap(epochMilli - windowMilliSeconds, true).values();
        for(Long count: old){
            this.requestCountInWindow -= count;
        }
        old.clear();
        if(requestCountInWindow < rate){
            requestCountInWindow++;
            millisecondCounter.merge(epochMilli, 1L, (prior, present) -> prior+1);
            return true;
        }
        return false;
    }
}
