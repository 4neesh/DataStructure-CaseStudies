package com.practice.ratelimiter;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class RateLimitProcessor {

    private int partitionSize = 100;
    private Partition[] partitions = new Partition[partitionSize];

    public CompletableFuture<Boolean> processRequest(int userId, long timestamp) throws ExecutionException, InterruptedException {
        int partition = getPartition(userId);
        CompletableFuture<Boolean> result = partitions[partition].enqueue(userId, timestamp);
        return result;
    }

    private int getPartition(int userId){
        return userId % partitionSize;
    }
}
