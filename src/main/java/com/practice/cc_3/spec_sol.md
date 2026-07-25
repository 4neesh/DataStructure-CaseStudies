Problem 2: Trade Matching Engine — Full Details

High-Level Summary

The engine maintains two sides of the book — bids and asks — each as a sorted map of price levels. Within each price level, orders are held in a FIFO queue. An incoming order walks the opposite side's best price levels, fills against resting orders in time priority, and any residual rests in the book. A separate order-ID lookup map enables O(1) cancellations.

Read vs Write Priority: WRITE-HEAVY. Order submissions and cancellations are the critical hot path. Queries for best bid/ask and level quantities must be fast but are secondary.

Ideal Data Structures

1. TreeMap<Double, Deque<Order>> for each side:
    - Bids: natural descending order (Collections.reverseOrder()) so firstKey() = best bid
    - Asks: natural ascending order so firstKey() = best ask
    - Why TreeMap? Sorted access to best price is O(log P) for insertion, O(1) via firstEntry() for best price. P = number of distinct price levels (typically small, 10s-100s).

2. ArrayDeque<Order> (or LinkedList) per price level:
    - FIFO ordering within a level. Head = highest priority (earliest).
    - ArrayDeque preferred for cache performance; LinkedList acceptable if O(1) removal from middle is needed (via iterator for cancel).
    - Trade-off: ArrayDeque has O(n) middle removal. If cancels are very frequent, a LinkedList or a custom doubly-linked list with a node-reference map is better.

3. HashMap<Long, Order> — order ID to Order reference for O(1) cancel lookup.
    - The Order object also stores its price and side so the engine can locate it in the TreeMap and remove it from the level's queue.

4. Per-level aggregate quantity (int totalQty) maintained on the level container — avoids iterating the queue for getQuantityAtPrice.

Key Classes

- Order: orderId, side, price, remainingQty, timestamp, plus a reference to its position in the level queue (if using LinkedList with node pointers)
- PriceLevel: price, queue of orders, aggregate quantity
- BookSide: TreeMap of price levels, handles insertion/removal
- MatchingEngine: owns two BookSides and the orderId HashMap

Time Complexity

| Operation         | Time Complexity     | Notes |
|-------------------|---------------------|-------|
| submitOrder       | O(F * log P)        | F = number of fills, P = price levels. Each fill may exhaust a level requiring TreeMap removal at O(log P). Resting adds O(log P) for TreeMap put + O(1) for queue append. |
| cancelOrder       | O(1) lookup + O(n) or O(1) removal | O(1) with HashMap + doubly-linked list with node map. O(n) if using ArrayDeque (n = orders at that price level). |
| getBestBid/Ask    | O(1)                | TreeMap.firstEntry() is O(log P) technically, but cached by TreeMap impl. Alternatively, maintain a separate best-price cache. |
| getQuantityAtPrice| O(log P)            | TreeMap lookup + O(1) aggregate read from the PriceLevel. |

Space: O(N) where N = total resting orders across all levels.

Clarifying Questions a Strong Candidate Asks

1. "Can multiple orders have the same price and timestamp?" — Determines whether timestamp alone is sufficient for FIFO or if orderId should be a tiebreaker. (Answer: treat orderId as tiebreaker if timestamps collide.)

2. "Should I handle self-trading (same participant on both sides)?" — Common in real exchanges. (Answer: not required for this problem.)

3. "Are prices discrete tick sizes or continuous doubles?" — Affects whether a HashMap<Double> is viable instead of TreeMap. (Answer: continuous; use TreeMap. Strong candidates will mention the dangers of double equality and suggest rounding or long-encoded prices.)

4. "What is the expected book depth (number of price levels) vs. orders per level?" — Informs whether O(log P) matters. (Answer: P typically 50-200 levels, orders per level can be thousands.)

5. "Should fills be returned synchronously or published to a callback/listener?" — Architectural question. (Answer: return synchronously as a List<Fill> for simplicity.)

Edge Cases and Gotchas

- Sweeping multiple levels: a large aggressive BUY may exhaust the best ask level entirely, then continue to the next. The candidate must handle removing empty levels from the TreeMap during iteration (use iterator or pollFirstEntry).
- Double precision for prices: comparing doubles with == is fragile. A strong candidate will mention using a tolerance epsilon or encoding prices as longs (price * 10000 for 4 decimal places).
- Cancel of partially filled order: cancelOrder should remove the remaining quantity; already-filled quantity is not affected.
- Empty book: submitting a BUY when there are no asks should simply rest the order. getBestBid/getBestAsk should return NaN when the respective side is empty.
- Aggressive order that exactly fills: after matching, if residual quantity is 0, do NOT rest the order.
