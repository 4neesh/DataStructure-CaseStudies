# Solution: Market Data Conflation Engine

## High-Level Summary

This is a **real-time ingestion** problem with a **write-dominated hot path** and **multiple independent consumer states**. The core challenge is decoupling a very fast publisher from arbitrarily slow consumers without unbounded memory growth, while ensuring each consumer sees only what changed since its last poll.

The ideal solution uses a **global state map** (ConcurrentHashMap for latest values), a **per-consumer dirty set** tracking which keys changed, and careful design around thread safety between the publish and poll paths.

## Priority

- **Write priority (CRITICAL)**: `onUpdate` is the absolute hot path. It must be O(1) and lock-free or near-lock-free. Publishing should not block on any consumer's state.
- **Read priority**: `poll` is called at consumer's pace. O(D) where D is the number of dirty entries is acceptable.
- **`getLatest`**: O(1), reading from the global map.

## Expected Clarifying Questions from Candidate

- Are publishers and consumers on different threads? (Yes — publisher thread is separate from consumer threads)
- Can multiple publishers exist? (Single publisher for simplicity, but bonus for discussing multi-publisher)
- What happens if a consumer never polls? (It should not cause unbounded memory — conflation bounds this naturally)
- Can consumers subscribe to specific instruments? (Out of scope for initial design, but bonus for discussing)
- What does "conflation" mean precisely? (Only latest value per key is kept — intermediate updates are overwritten)

## Ideal Data Structures

1. **`ConcurrentHashMap<InstrumentFieldKey, VersionedValue>`** — the global truth map. Key is (instrumentId, field), value holds the latest double + sequence number. Updated atomically by the publisher. This is O(1) read/write and thread-safe.

2. **`HashMap<Integer, ConsumerState>`** — consumerId → consumer's conflation state.

3. **ConsumerState contains**:
    - **`Set<InstrumentFieldKey> dirtyKeys`** — tracks which (instrument, field) pairs have been updated since last poll. On `poll()`, iterate this set, look up current values from the global map, clear the set.
    - The dirty set naturally **caps memory** at (number of unique instrument×field pairs), regardless of update frequency. A consumer that never polls just has a full dirty set — it doesn't accumulate N copies of updates.

4. **Alternative advanced approach**: Use a **global sequence counter** and a **per-consumer high-water mark**. The publisher writes updates into a shared log (bounded ring buffer). Each consumer tracks the last sequence it consumed. On poll, the consumer scans from its high-water mark to the current sequence. This is more cache-friendly and avoids per-consumer dirty sets, but requires the ring buffer to be large enough that slow consumers aren't lapped.

### Thread Safety Design

- **Publisher thread**: Writes to global ConcurrentHashMap (lock-free CAS) and marks keys dirty in each consumer's dirty set.
- **Consumer thread**: Reads from global map and clears its own dirty set.
- The dirty set needs synchronization between publisher (writing) and consumer (reading/clearing). Options:
    - `ConcurrentHashMap.newKeySet()` — safe but contended
    - **Swap-on-poll**: Consumer swaps the dirty set with an empty set atomically (using `AtomicReference<Set>`), then iterates the old set. Publisher always writes to the current set. This minimizes contention.

## Time Complexities

| Operation | Complexity | Notes |
|-----------|-----------|-------|
| `onUpdate` | **O(C)** | Update global map O(1) + mark dirty in C consumers' sets O(1) each. C = consumer count. |
| `poll(consumerId)` | **O(D)** | D = number of dirty keys since last poll. Iterate dirty set, look up global map. |
| `getLatest(inst, field)` | **O(1)** | Direct ConcurrentHashMap lookup. |
| `registerConsumer` | **O(1)** | Create new ConsumerState. |
| `deregisterConsumer` | **O(1)** | Remove ConsumerState. |

## Key Design Decisions a Strong Candidate Will Discuss

1. **Why conflation works**: By only keeping the latest value per key, memory is bounded by the number of unique keys, not the number of updates. This is the fundamental insight — 1M updates/sec to 100 instruments × 5 fields = at most 500 dirty entries per consumer.

2. **Publisher should not block on consumers**: If the publisher has to acquire a lock held by a slow consumer, it stalls the entire data pipeline. The swap-on-poll pattern or lock-free structures prevent this.

3. **Dirty set vs. versioning**: Per-consumer dirty sets are simpler. Versioning (ring buffer + high-water marks) is more scalable but adds complexity around slow consumers being lapped. The candidate should discuss both.

4. **Memory bound guarantee**: With dirty sets: O(C × K) where C = consumers, K = unique keys. With ring buffer: O(buffer size). Both are bounded.

5. **Sequence numbers for staleness**: Consumers can use sequence numbers to detect if they're falling behind (their poll returns data that's many sequences old).

## Red Flags in Candidate Solutions

- Storing every update per consumer (unbounded memory — defeats the purpose of conflation)
- Using a BlockingQueue per consumer (queues don't conflate — they accumulate)
- Publisher acquiring a consumer's lock (blocking the hot path)
- No strategy for thread safety — hand-waving "just use synchronized"
- Not recognizing that the dirty set is bounded by the key space, not update frequency
