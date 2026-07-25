package com.cases.ratelimiter;

import java.util.concurrent.ConcurrentHashMap;

public class RateLimiter {

    private ConcurrentHashMap<Integer, User> userIdMap = new ConcurrentHashMap<>();

    public void registerUser(int userId, long windowMillis, long rate){
        userIdMap.put(userId, new User(windowMillis, rate, userId));
    }

    public boolean deregister(int userId){
        if(userIdMap.containsKey(userId)) {
            userIdMap.remove(userId);
            return true;
        }
        return false;
    }
    public boolean onHandle(int userId, long millis){
        if(!userIdMap.containsKey(userId)) return false;
        User user = userIdMap.get(userId);
        return user.enque(millis);
    }

    public long getCount(int userId, long millis){
        User user = userIdMap.get(userId);
        return user.getCount(millis);
    }
}
