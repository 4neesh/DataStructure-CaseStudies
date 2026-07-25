Problem 1: Real-Time VWAP Engine — Full Details

High-Level Summary

The engine maintains per-symbol sliding windows of trade data and running accumulators for the VWAP numerator (sum of price*quantity) and denominator (sum of quantity). A ring buffer (circular array) or ArrayDeque per symbol stores trades in arrival order. On each ingestion or query, stale trades are evicted from the front of the buffer and their contributions subtracted from the running totals, giving O(1) amortised VWAP computation.

Read vs Write Priority: WRITE-HEAVY. Trades arrive at high throughput; VWAP queries are less frequent but must be fast. The design optimises for O(1) amortised ingestion while keeping queries O(1) after lazy eviction.

Ideal Data Structures

1. HashMap<String, SymbolState> — O(1) lookup to route incoming trades/queries to the correct per-symbol state.

2. ArrayDeque<Trade> (or circular array / ring buffer) per symbol — stores trades in FIFO order within the window. Trades are appended at the tail; stale trades are polled from the head during eviction.
    - Why not a TreeMap keyed by timestamp? Insertion is O(log n) vs O(1) for deque. Since timestamps are monotonically non-decreasing, we never need random-access by time — sequential eviction from the head is sufficient.
    - Why not a LinkedList? ArrayDeque has better cache locality and lower per-element overhead.

3. Running accumulators (double sumPriceQty, long sumQty) per symbol — avoids recomputing VWAP from scratch on every query. Eviction subtracts; insertion adds.

Key Classes

- Trade: value object (symbol, price, quantity, timestamp)
- SymbolState: holds the deque, running accumulators, and windowMs
- VWAPEngine: top-level coordinator, owns the HashMap

Time Complexity

| Operation     | Time Complexity       | Notes |
|---------------|-----------------------|-------|
| addSymbol     | O(1)                  | HashMap put |
| onTrade       | O(1) amortised        | Append to deque tail + update accumulators. Lazy eviction on next access. |
| getVWAP       | O(k) worst case       | k = number of stale trades evicted. Amortised O(1) since each trade is evicted exactly once. |
| getWindowVolume | O(k) worst case     | Same lazy eviction as getVWAP. |

Space: O(T) where T is the total number of trades currently within all active windows.

Clarifying Questions a Strong Candidate Asks

1. "Are timestamps guaranteed monotonically increasing, or can trades arrive out of order?" — This determines whether a simple deque suffices or whether insertion into sorted position is needed. (Answer: monotonically non-decreasing within a symbol.)

2. "Is the window wall-clock time or event time?" — Affects whether the system needs to handle clock skew or late arrivals. (Answer: event time, using the trade's timestamp.)

3. "How many symbols and what peak trade rate should I design for?" — Informs whether per-symbol data structures are appropriate vs. a shared structure. (Answer: thousands of symbols, peak thousands of trades/sec per active symbol.)

4. "Should eviction be eager (timer-driven) or lazy (on next access)?" — Trade-off between write-path cost and query latency predictability. (Answer: lazy is acceptable; discuss trade-offs.)

5. "What should happen if getVWAP is called for an unregistered symbol?" — Throw, return NaN, or auto-register? (Answer: throw IllegalArgumentException.)

Edge Cases and Gotchas

- Quiet period after burst: if no trades arrive for a long time, the deque still holds stale trades. The next query must evict potentially many trades. A strong candidate will mention this and discuss whether a background eviction thread is worthwhile for latency-sensitive deployments.
- Numerical precision: sumPriceQty can grow very large with high volumes. Using double is acceptable for an interview but the candidate should acknowledge potential floating-point drift and mention Kahan summation or BigDecimal as production alternatives.
- Zero quantity edge: if all trades in the window have quantity 0 (degenerate), division by zero yields NaN — this is the correct behaviour per spec.
- Multiple trades at the same timestamp: since timestamps are non-decreasing (not strictly increasing), the deque handles this naturally — FIFO within the same timestamp.
