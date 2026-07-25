# Solution: Rate Limiter

## Problem Recap

Design a rate limiter that controls API request rates per client, supporting three strategies: Fixed Window, Sliding Window Log, and Token Bucket.

---

## Strategy Analysis & Trade-offs

| Strategy | Accuracy | Memory | Time per Request | Burst Behavior |
|---|---|---|---|---|
| Fixed Window | Low — boundary spike problem | O(C) where C = clients | O(1) | Allows 2x burst at window boundaries |
| Sliding Window Log | Exact | O(C * R) where R = requests in window | O(log R) amortized | No burst — exact count |
| Token Bucket | Approximate — allows controlled bursts | O(C) | O(1) | Allows burst up to bucket capacity |

### When to use which?

- **Fixed Window**: Simple rate limiting where occasional boundary spikes are acceptable (e.g., non-critical internal APIs).
- **Sliding Window Log**: When exact precision is required (e.g., billing, compliance, SLA enforcement).
- **Token Bucket**: When you want to allow short bursts while enforcing a long-term average rate (e.g., public APIs, CDN throttling). This is the most commonly used strategy in production.

---

## Solution 1: Fixed Window Rate Limiter

### Approach

Divide time into fixed intervals of `windowSizeMs`. For each client, track the current window's start time and request count. When a request arrives:

1. Compute the current window: `currentWindow = now / windowSizeMs`.
2. If the client's stored window matches, check the count against `maxRequests`.
3. If the window has rolled over, reset the count.

### Data Structures

```
HashMap<String, WindowState>
    where WindowState = { long windowId, int count }
```

### Complexity

- `allowRequest`: **O(1)** — HashMap lookup + arithmetic.
- Space: **O(C)** — one entry per active client.

### The Boundary Problem

A client can send `maxRequests` at the end of window N and `maxRequests` at the start of window N+1, resulting in `2 * maxRequests` within a `windowSizeMs`-sized span crossing the boundary.

```
Window N            |  Window N+1
       ████████████ | ████████████
       ^--- 100 reqs at end      ^--- 100 reqs at start
       |<---- windowSizeMs ----->|
               200 requests in this span!
```

This is a known limitation. The Sliding Window Log strategy eliminates it.

---

## Solution 2: Sliding Window Log Rate Limiter

### Approach

For each client, maintain a log of request timestamps. When a request arrives:

1. Remove all timestamps older than `now - windowSizeMs` (cleanup expired entries).
2. If the log size is less than `maxRequests`, add the current timestamp and allow.
3. Otherwise, reject.

### Data Structures

```
HashMap<String, Deque<Long>>
    where Deque stores timestamps in arrival order
```

We use a `Deque` (specifically `ArrayDeque`) because:
- Timestamps arrive in order, so the oldest is always at the front.
- Cleanup removes from the front — O(1) per removal.
- New timestamps are appended to the back — O(1).

### Complexity

- `allowRequest`: **O(K)** amortized where K = number of expired entries removed in this call. Each timestamp is inserted once and removed once across its lifetime, so the amortized cost per request is O(1).
- Space: **O(C * maxRequests)** worst case — each client can have up to `maxRequests` timestamps stored.

### Why not TreeMap or sorted structure?

Timestamps arrive in order. There's no need to sort. A simple `Deque` with front-removal is optimal.

---

## Solution 3: Token Bucket Rate Limiter

### Approach

For each client, maintain a bucket with:
- `tokens` (double) — current token count
- `lastRefillTime` (long) — when tokens were last calculated

When a request arrives:
1. Compute elapsed time since `lastRefillTime`.
2. Add `elapsed * refillRate` tokens (capped at `capacity`).
3. Update `lastRefillTime`.
4. If `tokens >= 1`, consume one token and allow. Otherwise, reject.

This is a **lazy refill** — tokens are calculated on demand, not via a background timer. This is both simpler and more efficient.

### Data Structures

```
HashMap<String, Bucket>
    where Bucket = { double tokens, long lastRefillTimeNanos }
```

### Complexity

- `allowRequest`: **O(1)** — HashMap lookup + arithmetic.
- Space: **O(C)** — one bucket per client.

### Why lazy refill?

A timer-based refill would require a background thread, introduce synchronization overhead, and consume resources even for inactive clients. Lazy refill computes the exact same result with zero overhead for inactive clients.

---

## Edge Cases

| Case | Handling |
|---|---|
| First request from a client | Create state on demand (no pre-registration needed). |
| Clock going backward (NTP adjustment) | Use `System.nanoTime()` for elapsed-time calculations (monotonic). Use `System.currentTimeMillis()` only for absolute window IDs. |
| Very long idle period | Fixed Window: window resets naturally. Sliding Window: all entries expire on next cleanup. Token Bucket: refill caps at capacity. |
| `maxRequests = 0` | All requests rejected. |
| Memory growth from inactive clients | Periodically sweep and evict clients with no recent activity (discussed in concurrent section). |

---

## Java Implementation

```java
import java.util.*;

// --- Common interface ---

interface RateLimiter {
    boolean allowRequest(String clientId);
}

// =====================================================
// Strategy 1: Fixed Window
// =====================================================

class FixedWindowRateLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;
    private final Map<String, long[]> clientState = new HashMap<>();
    // clientState maps clientId -> [windowId, count]

    public FixedWindowRateLimiter(int maxRequests, long windowSizeMs) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeMs;
    }

    @Override
    public boolean allowRequest(String clientId) {
        long now = System.currentTimeMillis();
        long currentWindow = now / windowSizeMs;

        long[] state = clientState.get(clientId);
        if (state == null || state[0] != currentWindow) {
            // New client or new window — reset
            clientState.put(clientId, new long[]{currentWindow, 1});
            return true;
        }

        if (state[1] < maxRequests) {
            state[1]++;
            return true;
        }

        return false;
    }
}

// =====================================================
// Strategy 2: Sliding Window Log
// =====================================================

class SlidingWindowLogRateLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;
    private final Map<String, Deque<Long>> clientLogs = new HashMap<>();

    public SlidingWindowLogRateLimiter(int maxRequests, long windowSizeMs) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeMs;
    }

    @Override
    public boolean allowRequest(String clientId) {
        long now = System.currentTimeMillis();
        long windowStart = now - windowSizeMs;

        Deque<Long> log = clientLogs.computeIfAbsent(clientId, k -> new ArrayDeque<>());

        // Evict expired entries from the front
        while (!log.isEmpty() && log.peekFirst() <= windowStart) {
            log.pollFirst();
        }

        if (log.size() < maxRequests) {
            log.addLast(now);
            return true;
        }

        return false;
    }
}

// =====================================================
// Strategy 3: Token Bucket
// =====================================================

class TokenBucketRateLimiter implements RateLimiter {
    private final int capacity;
    private final double refillRate; // tokens per second

    private static class Bucket {
        double tokens;
        long lastRefillNanos;

        Bucket(double tokens, long lastRefillNanos) {
            this.tokens = tokens;
            this.lastRefillNanos = lastRefillNanos;
        }
    }

    private final Map<String, Bucket> buckets = new HashMap<>();

    public TokenBucketRateLimiter(int capacity, double refillRate) {
        this.capacity = capacity;
        this.refillRate = refillRate;
    }

    @Override
    public boolean allowRequest(String clientId) {
        long nowNanos = System.nanoTime();

        Bucket bucket = buckets.get(clientId);
        if (bucket == null) {
            // New client — start with a full bucket minus this request
            buckets.put(clientId, new Bucket(capacity - 1.0, nowNanos));
            return true;
        }

        // Lazy refill
        double elapsedSeconds = (nowNanos - bucket.lastRefillNanos) / 1_000_000_000.0;
        bucket.tokens = Math.min(capacity, bucket.tokens + elapsedSeconds * refillRate);
        bucket.lastRefillNanos = nowNanos;

        if (bucket.tokens >= 1.0) {
            bucket.tokens -= 1.0;
            return true;
        }

        return false;
    }
}
```

---

## Adapting for Multithreaded Requirements

In a multithreaded environment, multiple threads call `allowRequest` concurrently for the same or different clients. The single-threaded implementations above will produce race conditions — two threads might both read count=99 and both allow, exceeding the limit.

### Strategy 1: Synchronized per Client (Recommended for Moderate Load)

Use `ConcurrentHashMap` with per-client locking to avoid a global bottleneck:

```java
class ThreadSafeFixedWindowRateLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;
    private final ConcurrentHashMap<String, long[]> clientState = new ConcurrentHashMap<>();

    public ThreadSafeFixedWindowRateLimiter(int maxRequests, long windowSizeMs) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeMs;
    }

    @Override
    public boolean allowRequest(String clientId) {
        long now = System.currentTimeMillis();
        long currentWindow = now / windowSizeMs;

        // compute() is atomic per key in ConcurrentHashMap
        boolean[] allowed = {false};
        clientState.compute(clientId, (key, state) -> {
            if (state == null || state[0] != currentWindow) {
                allowed[0] = true;
                return new long[]{currentWindow, 1};
            }
            if (state[1] < maxRequests) {
                state[1]++;
                allowed[0] = true;
            }
            return state;
        });
        return allowed[0];
    }
}
```

`ConcurrentHashMap.compute()` locks at the bucket (segment) level for the given key, so:
- Different clients are handled in parallel (no contention).
- Same-client requests are serialized (correct counting).

**Complexity**: O(1) per request, no global lock.

### Strategy 2: AtomicReference with CAS (Lock-Free for Token Bucket)

```java
class CASTokenBucketRateLimiter implements RateLimiter {
    private final int capacity;
    private final double refillRate;

    private static record BucketState(double tokens, long lastRefillNanos) {}

    private final ConcurrentHashMap<String, AtomicReference<BucketState>> buckets =
        new ConcurrentHashMap<>();

    public CASTokenBucketRateLimiter(int capacity, double refillRate) {
        this.capacity = capacity;
        this.refillRate = refillRate;
    }

    @Override
    public boolean allowRequest(String clientId) {
        long nowNanos = System.nanoTime();
        AtomicReference<BucketState> ref = buckets.computeIfAbsent(
            clientId,
            k -> new AtomicReference<>(new BucketState(capacity, nowNanos))
        );

        while (true) {
            BucketState current = ref.get();
            double elapsed = (nowNanos - current.lastRefillNanos) / 1_000_000_000.0;
            double newTokens = Math.min(capacity, current.tokens + elapsed * refillRate);

            if (newTokens < 1.0) {
                return false;
            }

            BucketState updated = new BucketState(newTokens - 1.0, nowNanos);
            if (ref.compareAndSet(current, updated)) {
                return true;
            }
            // CAS failed — another thread modified it; retry
        }
    }
}
```

**Pros**: Truly lock-free. Excellent under moderate contention.
**Cons**: Under extreme contention on the same client, CAS retries can spin. In practice, this is rare — a single client rarely has thousands of simultaneous threads.

### Strategy 3: Striped Locks (Sliding Window Log)

The sliding window log mutates a `Deque`, which can't be updated atomically. Use striped locks to reduce contention:

```java
class StripedSlidingWindowRateLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;
    private final ConcurrentHashMap<String, Deque<Long>> clientLogs = new ConcurrentHashMap<>();
    private final Object[] locks;

    public StripedSlidingWindowRateLimiter(int maxRequests, long windowSizeMs, int stripeCount) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeMs;
        this.locks = new Object[stripeCount];
        for (int i = 0; i < stripeCount; i++) {
            locks[i] = new Object();
        }
    }

    private Object lockFor(String clientId) {
        return locks[(clientId.hashCode() & 0x7FFFFFFF) % locks.length];
    }

    @Override
    public boolean allowRequest(String clientId) {
        long now = System.currentTimeMillis();
        long windowStart = now - windowSizeMs;

        synchronized (lockFor(clientId)) {
            Deque<Long> log = clientLogs.computeIfAbsent(clientId, k -> new ArrayDeque<>());
            while (!log.isEmpty() && log.peekFirst() <= windowStart) {
                log.pollFirst();
            }
            if (log.size() < maxRequests) {
                log.addLast(now);
                return true;
            }
            return false;
        }
    }
}
```

**Pros**: Different clients (on different stripes) never contend. Scales linearly with stripe count.
**Cons**: Hash collisions cause unrelated clients to share a lock. 64–256 stripes are sufficient to make this negligible.

---

## Adapting for Highly Concurrent Requirements

For systems handling millions of requests/sec (e.g., CDN edge nodes, API gateways), per-request locking and HashMap operations become bottlenecks due to cache misses, contention, and GC pressure.

### Pattern 1: Approximate Counting with LongAdder (Highest Throughput)

For fixed window, replace per-client atomic counters with `LongAdder`, which distributes the count across CPU cache lines to minimize contention:

```java
class HighThroughputFixedWindowLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;

    private static class WindowCounter {
        volatile long windowId;
        final LongAdder count = new LongAdder();
    }

    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public HighThroughputFixedWindowLimiter(int maxRequests, long windowSizeMs) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeMs;
    }

    @Override
    public boolean allowRequest(String clientId) {
        long now = System.currentTimeMillis();
        long currentWindow = now / windowSizeMs;

        WindowCounter counter = counters.computeIfAbsent(clientId, k -> new WindowCounter());

        if (counter.windowId != currentWindow) {
            // Window rolled over — reset (small race here is acceptable for approximate limiting)
            synchronized (counter) {
                if (counter.windowId != currentWindow) {
                    counter.count.reset();
                    counter.windowId = currentWindow;
                }
            }
        }

        counter.count.increment();
        // LongAdder.sum() is eventually consistent — may briefly over-admit
        return counter.count.sum() <= maxRequests;
    }
}
```

**Trade-off**: This is approximate. Under extreme concurrency, a few extra requests may slip through at the limit boundary. For most rate limiting use cases (protecting backend resources), this is acceptable. If exact enforcement is required, use the CAS-based approach.

### Pattern 2: Distributed Rate Limiting (Multi-Node)

For systems behind a load balancer where requests for the same client hit different nodes:

```
Client → Load Balancer → Node 1 ─┐
                         Node 2 ─┤──→ Shared Counter (Redis / Memcached)
                         Node 3 ─┘
```

**Redis-based approach** (most common in production):

```
MULTI
  INCR rate:{clientId}:{windowId}
  EXPIRE rate:{clientId}:{windowId} {windowSizeSeconds}
EXEC
```

- Atomic increment + TTL-based expiry.
- Redis handles serialization — no application-level locking needed.
- Latency: ~0.1–0.5ms per request (network hop).

**Local + Global hybrid** (lowest latency):

```java
class HybridRateLimiter implements RateLimiter {
    private final LocalRateLimiter local;  // per-node, in-memory
    private final GlobalRateLimiter global; // Redis-backed

    @Override
    public boolean allowRequest(String clientId) {
        // Fast path: reject locally if already over local quota
        if (!local.allowRequest(clientId)) {
            return false;
        }
        // Slow path: check global count periodically (every Nth request)
        if (shouldSyncGlobal(clientId)) {
            return global.allowRequest(clientId);
        }
        return true;
    }
}
```

Each node gets `maxRequests / numNodes` as its local quota. Periodically syncs with the global counter to correct drift. This gives sub-microsecond latency for most requests while maintaining global accuracy.

### Pattern 3: Time-Wheel Based Cleanup

For millions of clients, scanning a `HashMap` to evict expired entries is expensive. A **hierarchical time wheel** efficiently expires stale client state:

```java
class TimeWheelCleaner {
    // Wheel with 1-second resolution, 3600 slots (1 hour)
    private final Set<String>[] wheel = new Set[3600];
    private int currentSlot = 0;

    // When a client makes a request, register it in the future expiry slot
    void register(String clientId, long expiryMs) {
        int slot = (currentSlot + (int)(expiryMs / 1000)) % wheel.length;
        wheel[slot].add(clientId);
    }

    // Called every second by a background timer
    void tick() {
        currentSlot = (currentSlot + 1) % wheel.length;
        Set<String> expired = wheel[currentSlot];
        for (String clientId : expired) {
            evictIfStale(clientId);
        }
        expired.clear();
    }
}
```

This ensures cleanup cost is proportional to the number of expiring entries, not total entries — critical when tracking millions of clients.

### Summary: Concurrency Strategy Selection

| Scale | Strategy | Accuracy | Latency |
|---|---|---|---|
| Single-threaded | Plain HashMap | Exact | Nanoseconds |
| Multi-threaded, single node | ConcurrentHashMap.compute / CAS | Exact | Sub-microsecond |
| High throughput, single node | LongAdder + approximate counting | Approximate (~1-2% over-admission) | Sub-microsecond |
| Multi-node | Redis INCR with TTL | Exact (per-window) | 0.1–0.5ms |
| Multi-node, latency-sensitive | Local + Global hybrid | Near-exact | Sub-microsecond (local), ms (sync) |

### Key Principles for Concurrent Rate Limiters

1. **Separate the hot path from cleanup** — never block `allowRequest` on eviction. Use background threads or time wheels.
2. **Accept approximate results when exact isn't needed** — most rate limiters exist to protect resources, not enforce billing. Over-admitting 1% is fine.
3. **Minimize per-request allocations** — avoid creating objects on every `allowRequest` call. Pre-allocate bucket structures.
4. **Use monotonic clocks for duration** — `System.nanoTime()` for elapsed-time calculations. `System.currentTimeMillis()` can jump backward (NTP sync).
5. **Design for the common case** — most requests are allowed. Optimize the allow path; the reject path can be slower.
