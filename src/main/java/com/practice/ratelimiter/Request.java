package com.practice.ratelimiter;

import java.util.concurrent.CompletableFuture;

public class Request {

    private long timestamp;
    private CompletableFuture<Boolean> result;
    private int userId;

    public Request(int userId, long timestamp) {
        this.userId = userId;
        this.timestamp = timestamp;
        this.result = new CompletableFuture<>();
    }

    public CompletableFuture<Boolean> getResult() {
        return result;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public int getUserId() {
        return userId;
    }
}
