# Solution: Market Data Conflation Engine

## High-Level Summary

The system uses three coordinated structures:

1. **HashMap** (`instrument → field → value`) for the current canonical state — always holds the latest value for every known field.
2. **ArrayList** as an append-only **change log** of `(instrument, field)` references — records what changed and in what order.
3. **ConcurrentHashMap** of **per-consumer cursors** (integer indices into the change log) — each consumer tracks how far it has read.

On update, the producer writes the new value into the state map and appends a reference to the log — both O(1). On poll, a consumer scans the log from its cursor forward, collects the unique set of changed `(instrument, field)` keys, then looks up the latest values from the state map. This naturally conflates: even if `"AAPL/bid"` was logged 500 times since the last poll, the consumer resolves it once from the state map.

A **ReadWriteLock** provides thread safety: the producer takes the write lock; consumers take the read lock (allowing concurrent polls).

## System Priority

| Dimension | Characterization |
|-----------|-----------------|
| **Write throughput** | Extreme — tens of thousands of updates/sec on one producer thread |
| **Read frequency** | Moderate — tens of consumers polling at 10ms–1s intervals |
| **Optimization target** | O(1) writes; poll cost proportional to changes, not total state size |

The write path must be ultra-fast: a single lock acquisition + HashMap put + ArrayList append. The read path should scale with *what changed* (not the full state), and multiple consumers should poll concurrently.

## Data Structure Design

```
currentState:  HashMap<String, HashMap<String, Double>>
                         │                   │
                    instrument          field → latest value

changeLog:     ArrayList<UpdateRef>     ← append-only, ordered by arrival
                         │
                   UpdateRef(instrument, field)

consumerCursors: ConcurrentHashMap<String, Integer>
                              │            │
                         consumerId → index into changeLog
```

**Why a global change log instead of per-consumer dirty sets?**
- Per-consumer dirty sets require O(C) work per update (insert into each consumer's set). With C=10 consumers and 50K updates/sec, that's 500K set operations/sec on the producer thread.
- The global log requires O(1) per update (one ArrayList append). Consumers do their own O(U) scan on poll, where U = updates since their last poll. This shifts work from the hot producer thread to the cooler consumer threads.
- Trade-off: if U is very large (slow consumer), the poll scan is expensive. But the alternative (per-consumer dirty sets) penalizes the producer on every update regardless.

**Why ArrayList over LinkedList?**
- ArrayList provides O(1) indexed access and cache-friendly sequential scan. The change log is only appended to and scanned forward — no random inserts or deletes.
- LinkedList has O(N) indexed access and poor cache behavior.

**Why ReadWriteLock over synchronized?**
- Multiple consumers can poll simultaneously (read lock allows concurrent readers).
- `synchronized` would serialize all polls, creating unnecessary contention with 10+ consumers.

**Why ConcurrentHashMap for cursors?**
- Each consumer only updates its own cursor. ConcurrentHashMap avoids lock contention between consumers and doesn't require the global lock for cursor reads/writes.

## Time Complexity

| Operation | Complexity | Notes |
|-----------|-----------|-------|
| `onUpdate` | O(1) | HashMap put + ArrayList append (amortized) |
| `registerConsumer` | O(1) | ConcurrentHashMap put |
| `poll` | O(U + C) | U = log entries scanned; C = unique changed keys (C ≤ U) |
| `getSnapshot` | O(F) | F = number of fields for the instrument |
| `trimChangeLog` | O(N + consumers) | N = entries removed; cursor adjustment |
| Space | O(S×F + L) | S×F = state entries; L = log size |

The poll cost is dominated by the log scan (O(U)), but the actual state lookups are only O(C) where C is the number of unique changed keys. For highly active instruments, C << U because many log entries resolve to the same key.

## Key Design Decisions

1. **Conflation semantics**: The consumer always sees the *latest* value, never intermediate ones. This is achieved by separating the "what changed" (log) from "what's the value" (state map). The log identifies keys to look up; the state map provides current values.

2. **Two-phase poll** (scan then lookup): First, scan the log to collect unique changed keys into a `Map<instrument, Set<field>>`. Then, look up each key once in the state map. This avoids redundant lookups when the same key appears many times in the log.

3. **Memory bounding**: The change log grows without bound unless trimmed. `trimChangeLog` finds the minimum cursor across all consumers and removes all log entries before it. In production, this would be called periodically (e.g., every 5 seconds). For stronger bounds, use a **ring buffer** with a fixed capacity — slow consumers that fall behind receive a full snapshot on their next poll.

4. **Thread model**: The single-writer/multiple-reader pattern maps naturally to ReadWriteLock. The write lock is held only for the duration of one HashMap put + one ArrayList append — minimal contention.

5. **Sequence numbers**: The problem provides sequence numbers but they aren't needed in the optimal solution. The change log's array index serves as an implicit sequence number. Explicit sequence numbers could be useful for out-of-order detection or distributed scenarios.

## Complete Implementation

```java
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ConflationEngine {

    private record UpdateRef(String instrument, String field) {}

    // Canonical current state: instrument -> field -> latest value
    private final Map<String, Map<String, Double>> currentState = new HashMap<>();

    // Append-only log of what changed, in update order
    private final List<UpdateRef> changeLog = new ArrayList<>();

    // Per-consumer read cursor into the change log
    private final ConcurrentHashMap<String, Integer> consumerCursors
            = new ConcurrentHashMap<>();

    // Protects currentState and changeLog
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    /**
     * Ingest a market data update. Called on the single producer thread.
     * O(1) amortized.
     */
    public void onUpdate(String instrument, String field, double value,
                         long sequenceNumber) {
        lock.writeLock().lock();
        try {
            currentState.computeIfAbsent(instrument, k -> new HashMap<>())
                        .put(field, value);
            changeLog.add(new UpdateRef(instrument, field));
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Register a new consumer. The consumer will only see updates
     * that arrive after registration.
     */
    public void registerConsumer(String consumerId) {
        lock.readLock().lock();
        try {
            consumerCursors.put(consumerId, changeLog.size());
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Poll for all changes since this consumer's last poll.
     * Returns a conflated view: instrument -> field -> latest value.
     * Only includes fields that changed since the last poll.
     * Called on the consumer's own thread. O(U + C).
     */
    public Map<String, Map<String, Double>> poll(String consumerId) {
        lock.readLock().lock();
        try {
            Integer cursor = consumerCursors.get(consumerId);
            if (cursor == null) return Collections.emptyMap();

            int logSize = changeLog.size();
            if (cursor >= logSize) return Collections.emptyMap();

            // Phase 1: scan the log to collect unique changed keys
            Map<String, Set<String>> changedKeys = new HashMap<>();
            for (int i = cursor; i < logSize; i++) {
                UpdateRef ref = changeLog.get(i);
                changedKeys.computeIfAbsent(ref.instrument(), k -> new HashSet<>())
                           .add(ref.field());
            }

            // Phase 2: resolve latest values from the canonical state
            Map<String, Map<String, Double>> result = new HashMap<>();
            for (var entry : changedKeys.entrySet()) {
                String instrument = entry.getKey();
                Map<String, Double> stateFields = currentState.get(instrument);
                if (stateFields == null) continue;

                Map<String, Double> resultFields = new HashMap<>();
                for (String field : entry.getValue()) {
                    Double value = stateFields.get(field);
                    if (value != null) {
                        resultFields.put(field, value);
                    }
                }
                if (!resultFields.isEmpty()) {
                    result.put(instrument, resultFields);
                }
            }

            // Advance cursor
            consumerCursors.put(consumerId, logSize);
            return result;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get the full current snapshot for an instrument.
     * Returns a defensive copy. O(F) where F = number of fields.
     */
    public Map<String, Double> getSnapshot(String instrument) {
        lock.readLock().lock();
        try {
            Map<String, Double> fields = currentState.get(instrument);
            return fields == null
                    ? Collections.emptyMap()
                    : new HashMap<>(fields);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Remove processed log entries that all consumers have passed.
     * Should be called periodically to bound memory growth.
     * Acquires write lock — blocks producers and consumers briefly.
     */
    public void trimChangeLog() {
        int minCursor = Integer.MAX_VALUE;
        for (int c : consumerCursors.values()) {
            minCursor = Math.min(minCursor, c);
        }

        if (minCursor <= 0 || minCursor == Integer.MAX_VALUE) return;

        lock.writeLock().lock();
        try {
            changeLog.subList(0, minCursor).clear();
            // Adjust all consumer cursors by the trimmed offset
            consumerCursors.replaceAll((id, cursor) -> cursor - minCursor);
        } finally {
            lock.writeLock().unlock();
        }
    }
}
```

## Ring Buffer Optimization (Discussion)

For production systems, replace the `ArrayList` change log with a fixed-capacity **ring buffer**:

```
class RingBuffer<T> {
    T[] buffer;       // fixed-size array
    int writePos;     // next write index (wraps around)
    long globalSeq;   // monotonic counter, never wraps

    void add(T item)        → O(1), overwrites oldest if full
    T get(long globalSeq)   → O(1), index = globalSeq % capacity
    long oldestSeq()        → globalSeq - size
}
```

**Advantages**:
- Bounded memory (capacity set at construction)
- No trim operation needed — old entries are overwritten automatically
- O(1) add with no amortized resizing

**Slow consumer handling**: If a consumer's cursor falls behind the ring buffer's oldest entry, the consumer has "fallen off" the buffer. Recovery options:
1. Deliver a full snapshot on next poll (reset consumer to current state)
2. Signal the consumer with a `RESET` flag so it knows data was lost
3. Use a combination: full snapshot + set cursor to current write position

Each consumer stores a `long globalSeq` (not an array index), and converts to a buffer index via `globalSeq % capacity` when scanning.

## Alternative: Per-Consumer Dirty Sets

Instead of a global log, each consumer maintains its own `Set<UpdateRef>`:

```java
// On each onUpdate:
for (Set<UpdateRef> dirtySet : consumerDirtySets.values()) {
    dirtySet.add(new UpdateRef(instrument, field));
}

// On poll: drain the set, look up values, return
```

**Trade-off**:
| | Global Log | Per-Consumer Dirty Sets |
|--|-----------|------------------------|
| onUpdate cost | O(1) | O(C) — must insert into C sets |
| poll cost | O(U) scan | O(D) drain — D = unique dirty keys |
| Memory | One log + C cursors | C sets, each up to S×F entries |
| Producer impact | Minimal | Proportional to consumer count |

Per-consumer dirty sets are simpler but push O(C) work onto the hot producer thread. Acceptable when C is very small (< 5). The global log approach is better for the stated problem (tens of consumers, extreme update rate).

## Interview Discussion Points

**What a strong candidate should cover:**

1. **Why not scan the full state map on poll?** With 1000 instruments × 5 fields = 5000 entries, scanning the full state to find changes is O(S×F) per poll. The change log approach is O(U) where U is only the updates since the last poll — much smaller for fast-polling consumers.

2. **Conflation correctness**: The candidate should explain why looking up from the state map (instead of storing values in the log) is both correct and memory-efficient. The log only stores references; the state map is the single source of truth.

3. **Thread safety analysis**: The candidate should identify the single-writer/multiple-reader pattern, justify ReadWriteLock over `synchronized`, and explain why ConcurrentHashMap is appropriate for consumer cursors.

4. **Memory bounding**: Without trimming, the log grows without bound. The candidate should propose a bounding strategy (periodic trim, ring buffer, or age-based expiry) and discuss the slow-consumer problem.

5. **Defensive copies in getSnapshot**: Returning `new HashMap<>(fields)` prevents consumers from seeing mutations to the internal state. The candidate should recognize this need.

6. **Lock granularity**: The write lock is held for a very short critical section (one map put + one list append). This minimizes contention with the many consumers holding read locks.

## Common Pitfalls

- **Storing values in the log** — wastes memory; the state map already has the latest value.
- **Using `synchronized` instead of ReadWriteLock** — serializes all consumers unnecessarily.
- **Returning the internal map from getSnapshot** — exposes mutable state to callers.
- **Scanning the full state on every poll** — O(S×F) per poll regardless of how much changed.
- **Forgetting memory bounding** — the log grows forever without a trim or ring buffer strategy.
- **Per-consumer dirty sets on the hot producer path** — O(C) per update adds latency to the producer thread.
- **Not handling the unregistered consumer case** — `poll("unknown")` should return empty, not NPE.
