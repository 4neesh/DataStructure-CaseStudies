Problem: Design a Market Data Conflation Engine

Design a system that receives high-frequency market data updates and delivers conflated (coalesced) snapshots to slower downstream consumers.

In a trading platform, raw market data can arrive at rates of hundreds of thousands of updates per second, but downstream consumers (GUIs, risk engines, analytics) can only process updates at a much lower rate. The conflation engine must ensure consumers always see the latest state without being overwhelmed.

Core Requirements

Each market update has:
- instrumentId (String)
- field (enum: BID, ASK, LAST, VOLUME, OPEN_INTEREST)
- value (double)
- sequenceNumber (long) — globally increasing

A conflation cycle:
- Updates accumulate between consumer polls
- When a consumer polls, it receives only the latest value for each (instrument, field) pair that changed since the last poll
- After a poll, the dirty set is cleared for that consumer

The system must support multiple independent consumers, each with their own conflation state.

Queries / Operations:
- Register a new consumer
- Deregister a consumer
- Publish an incoming market update
- Poll: retrieve all changed (instrument, field, value) triples for a given consumer since its last poll
- Get the latest value for a specific (instrument, field) regardless of consumer state

Additional Notes
- Publish is the hot path — it must be as fast as possible.
- Multiple consumers may poll at very different rates.
- A consumer that never polls should not cause unbounded memory growth.
- Sequence numbers can be used to detect staleness.
- All operations should aim to be efficient (discuss time complexity in interview).
- Consider thread safety between publishers and consumers.

```java
enum Field {
    BID, ASK, LAST, VOLUME, OPEN_INTEREST
}

class ConflationEngine {

    // === Consumer management ===

    // Register a new consumer; returns a unique consumerId
    public int registerConsumer();

    // Deregister a consumer and clean up its state
    public void deregisterConsumer(int consumerId);


    // === Publishing ===

    // Incoming market data update
    public void onUpdate(String instrumentId, Field field, double value, long sequenceNumber);


    // === Consumption ===

    // Retrieve all updates since last poll for this consumer
    // Returns list of (instrumentId, field, value) triples
    public List<MarketSnapshot> poll(int consumerId);

    // Get the latest value for a specific instrument/field
    public double getLatest(String instrumentId, Field field);
}
```
