package com.cases.ratelimiter;

import java.util.ArrayDeque;

public class User {

    private long windowMills;
    private long rate;
    private int id;
    private ArrayDeque<Long> queue;

    public User(long window, long rate, int id) {
        this.windowMills = window;
        this.rate = rate;
        this.id = id;
        this.queue = new ArrayDeque<>((int)rate);
    }

    public boolean enque(long millis){
        synchronized (this) {
            while (!queue.isEmpty() && queue.peek() < millis - windowMills) {
                queue.poll();
            }

            if (queue.size() < rate) {
                queue.add(millis);
                return true;
            } else {
                return false;
            }
        }
    }

    public long getCount(long millis) {
        synchronized (this) {
            while (!queue.isEmpty() && queue.peek() < millis - windowMills) {
                queue.poll();
            }
            return queue.size();
        }
    }
}
