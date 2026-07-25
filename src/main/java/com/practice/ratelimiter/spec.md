🧠 Question 2 — Real-Time Rate Limiter with Sliding Window
Context

You are building a rate limiting component for an API gateway.

Each user (identified by userId) makes requests to the system, and you must enforce limits to prevent abuse while maintaining high throughput.

Requirements
Incoming events
Each request contains:
userId
timestamp
Requests arrive in real time
Requests may be slightly out of order
Core functionality
1. Request handling

When a request arrives, you must decide:

✅ allow request
❌ reject request (rate limit exceeded)
2. Sliding window limit

Each user is allowed:

at most N requests in the last T seconds

The window must be strict (no approximation)
3. Per-user isolation
   Each user is tracked independently
   System must scale to many users
4. Query support

You must support:
one
Check if a request should be allowed
Retrieve current request count in window (per user)
5. Performance constraints
   Request handling must be very fast
   System must support high throughput
   Memory must be bounded
6. Edge cases
   Requests may arrive slightly out of order
   Bursts of traffic (many requests in short time)
   Long periods of inactivity per user