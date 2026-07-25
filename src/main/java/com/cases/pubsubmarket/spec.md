# Problem: Design a Market Data Conflation Engine

Design a data structure for a market data distribution system that receives high-frequency updates from an exchange and serves downstream consumers polling at their own pace.

The system must conflate (merge) rapid updates so that slower consumers always see the latest state for each field without being overwhelmed by intermediate values they can never process in time.

## Core Requirements

Each market data update has:
- `instrument` (String — e.g. "AAPL", "ES_F")
- `field` (String — e.g. "bid", "ask", "last", "volume")
- `value` (double)
- `sequenceNumber` (long — globally unique, monotonically increasing)

Consumer behavior:
- Consumers register with the system and poll for updates at their own rate
- When a consumer polls, it receives all instrument/field pairs that have **changed** since its last poll
- If the same instrument/field was updated multiple times between polls, the consumer sees **only the latest value**
- Each consumer operates independently — a slow consumer does not affect others

Snapshot:
- At any time, the full current state of any instrument (all its fields and values) can be queried

## Operational Characteristics

- Tens of thousands of updates per second across thousands of instruments
- Each instrument typically has 4–8 fields
- Consumers poll at different rates: some every 10ms, some every 1 second
- Number of registered consumers is small (tens, not thousands)
- Updates arrive on a **single producer thread**; consumers poll from **their own threads**

## Additional Notes

- Consider how to efficiently determine what has changed since a consumer's last poll without scanning the entire state.
- Memory usage should be bounded and not grow indefinitely as the system runs.
- Consider thread safety between the producer path and consumer poll paths.
- Sequence numbers are guaranteed to never wrap around.
- All operations should aim to be efficient (discuss time complexity in interview).
- Consider what happens when a slow consumer falls far behind.

## Current Implementation

```java
class ConflationEngine {

    // Called on the producer thread: ingest a market data update
    public void onUpdate(String instrument, String field, double value, long sequenceNumber);

    // Register a new consumer (may be called at any time)
    public void registerConsumer(String consumerId);

    // Called on a consumer's thread: get all changes since this consumer's last poll
    // Returns: instrument → (field → latest value) for all changed fields
    public Map<String, Map<String, Double>> poll(String consumerId);

    // Full current snapshot for an instrument (all known fields)
    public Map<String, Double> getSnapshot(String instrument);
}
```
