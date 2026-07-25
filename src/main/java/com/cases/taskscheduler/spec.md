Problem: Design a Trade Execution Queue

Design a trade execution queue for a smart order routing system. The system manages
pending parent orders across multiple symbols, supporting prioritized retrieval,
partial fills, cancellation, and time-based expiry.

Core Requirements

Each order has:
- orderId (int)
- symbol (String)
- side (BUY or SELL)
- quantity (int) — original requested quantity
- priority (int) — higher value = higher execution priority
- submissionTime (long) — epoch milliseconds when submitted
- ttlMillis (long) — time-to-live from submission

Order lifecycle:
- Orders begin in OPEN state upon submission
- A fill reduces remaining quantity; when remaining reaches 0, order becomes FILLED
- Orders can be explicitly cancelled (CANCELLED)
- Orders that exceed their TTL become EXPIRED
- Terminal states: FILLED, CANCELLED, EXPIRED — no further transitions allowed

Priority rules:
- Higher priority value = execute first
- If equal priority, earlier submission executes first (FIFO)

Additional Notes
- getNext must never return an expired, cancelled, or fully filled order
- Cancelling or expiring an order must be reflected in open quantity totals
- purgeExpired may be called periodically or on-demand — discuss trade-offs of eager vs lazy expiry
- Filling an order beyond its remaining quantity is an error — handle appropriately
- All operations should aim to be efficient (discuss time complexity in interview)
- You may assume orderId is unique

Current Implementation:

```java
enum Side {
    BUY,
    SELL
}

class ExecutionQueue {

    // Submit a new order
    public void submit(int orderId, String symbol, Side side, int quantity,
                       int priority, long submissionTime, long ttlMillis);

    // Cancel a pending order. No-op if already in a terminal state.
    public void cancel(int orderId);

    // Apply a fill to an order. Reduces remaining quantity.
    public void fill(int orderId, int fillQuantity);

    // Get the next highest-priority live order for a symbol.
    // Must not return expired, cancelled, or filled orders.
    // Returns null if no live orders exist for the symbol.
    public Order getNext(String symbol, long currentTimeMillis);

    // Total remaining quantity across all live orders for a symbol.
    public int getOpenQuantity(String symbol);

    // Remove all orders whose TTL has been exceeded as of the given time.
    // Returns the count of orders expired.
    public int purgeExpired(long currentTimeMillis);
}
```
