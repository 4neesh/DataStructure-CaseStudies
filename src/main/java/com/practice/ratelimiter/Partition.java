package com.practice.ratelimiter;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;

public class Partition {

    private Map<Integer, UserRate> userIdToUserRate;
    private Thread worker;
    private LinkedBlockingQueue<Request> processQueue;

    public Partition() {
        this.worker = new Thread(this::process);
        this.userIdToUserRate = new HashMap<>();
        this.worker.start();
        this.processQueue = new LinkedBlockingQueue<>();
    }

    public void registerUser(int userId){
        this.userIdToUserRate.computeIfAbsent(userId, k -> new UserRate(100, 10000));
    }

    public CompletableFuture<Boolean> enqueue(int userId, long epochMilli) {
        Request req = new Request(userId, epochMilli);
        try {
            this.processQueue.put(req);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        return req.getResult();

    }

    private void process() {
        while(true){
            Request latest;
            try {
                latest = this.processQueue.take();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            this.registerUser(latest.getUserId());
            boolean allowed = this.userIdToUserRate.get(latest.getUserId()).allowRequest(latest.getTimestamp());
            latest.getResult().complete(allowed);
        }
    }
}
