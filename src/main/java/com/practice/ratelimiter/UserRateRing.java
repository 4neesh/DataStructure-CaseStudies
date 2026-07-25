package com.practice.ratelimiter;

import java.time.Instant;

public class UserRateRing {

    private final long windowMilliSeconds;
    private long[][] millisecondCounter;
    private long requestCountInWindow;
    private int rate;
    private long lastRequest;

    public UserRateRing(int rate, long windowMilliSeconds) {
        this.windowMilliSeconds = windowMilliSeconds;
        this.rate = rate;
        this.millisecondCounter = new long[Math.toIntExact(windowMilliSeconds)][2];
        this.requestCountInWindow = 0;
        this.lastRequest = Long.MIN_VALUE;
    }

    public boolean allowRequest(long epochMilli){
        if(epochMilli < lastRequest - windowMilliSeconds ){
            //disregard data that falls before current window
            return false;
        }
        //fetch index
        int index = Math.toIntExact(epochMilli % windowMilliSeconds);
        long existingTimestamp = millisecondCounter[index][0];
        long existingCount = millisecondCounter[index][1];

        if(existingTimestamp != epochMilli){
            requestCountInWindow -= existingCount;
            if(requestCountInWindow<rate) {
                millisecondCounter[index][0] = epochMilli;
                millisecondCounter[index][1] = 1;
                requestCountInWindow++;
                return true;
            }
            return false;
        }
        if (requestCountInWindow >= rate) return false;

        millisecondCounter[index][1]++;
        requestCountInWindow++;
        return true;
    }


}
