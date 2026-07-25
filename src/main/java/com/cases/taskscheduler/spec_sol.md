# Solution: Trade Execution Queue

## High-Level Summary

A HashMap provides O(1) order lookup by ID for fast cancel/fill operations. Per-symbol
PriorityQueues ordered by (priority DESC, arrival sequence ASC) give O(log n) submit and
amortized O(log n) getNext with lazy deletion of stale entries. A TreeMap indexed by
absolute expiration timestamp enables efficient batch purge of expired orders via headMap.
A per-symbol running total gives O(1) open quantity queries.

**Pattern**: Priority ordering with mutation, lazy deletion, time-based expiry index,
multi-structure coordination (HashMap + PriorityQueue + TreeMap).

## Clarifying Q&A

**Q: Can an order receive multiple partial fills?**
A: Yes. Fills reduce remaining quantity incrementally until it reaches 0 (FILLED).

**Q: Can a fill exceed remaining quantity?**
A: No. Clamp to remaining quantity and log a warning. Do not throw — the execution engine
may send stale fill reports in edge cases.

**Q: Is getNext destructive (dequeue) or peek?**
A: Peek. It returns the next order without removing it. The order remains in the queue
until it is filled, cancelled, or expired. The execution engine calls fill() separately.

**Q: Can a cancelled or expired order receive a fill?**
A: No. Fills on terminal orders are no-ops.

**Q: How many symbols? How many concurrent orders?**
A: Hundreds to low thousands of symbols. Tens of thousands of concurrent orders total.

**Q: Is thread safety required?**
A: Not for core design. Discuss how you would make getNext + fill atomic if time permits.

**Q: Why is getOpenQuantity not time-aware?**
A: The running total does not automatically subtract expired-but-not-yet-purged orders.
The caller should invoke purgeExpired periodically. This is a deliberate trade-off for
O(1) reads vs. O(n) staleness correction. Discuss this tension.

## System Characteristics

| Dimension       | Profile                                        |
|-----------------|------------------------------------------------|
| Write frequency | High (submits, fills, cancels)                 |
| Read frequency  | High (getNext is the hot execution path)       |
| Priority        | **Balanced** — fast writes AND fast getNext    |
| Mutation        | Heavy — partial fills, cancellations, expiry   |
| Deletion model  | Lazy — mark and skip in PQ, batch purge via TreeMap |

## Data Structure Design

```
HashMap<Integer, Order>                    — O(1) order lookup by orderId
HashMap<String, PriorityQueue<Order>>      — per-symbol priority queue
TreeMap<Long, Set<Integer>>                — expiry time -> order IDs (batch purge index)
HashMap<String, Integer>                   — per-symbol open quantity running total
long sequenceCounter                       — monotonic counter for FIFO tie-breaking
```

**Why PriorityQueue with lazy deletion (not TreeSet)?**
Java's PriorityQueue offers O(log n) offer/poll but O(n) arbitrary removal. TreeSet gives
O(log n) removal but requires a total ordering via Comparator — feasible but more complex.
Lazy deletion avoids the O(n) remove cost: cancelled/expired/filled orders are flagged and
skipped during getNext. The stale entries are garbage-collected during getNext polls. This
trades a small amount of memory for consistently fast cancel/fill operations (O(1) mark).

**Why TreeMap for expiry index?**
TreeMap's headMap(cutoff, inclusive) returns a view of all entries with keys <= cutoff in
O(log m) where m = distinct expiry times. This enables efficient batch purge: iterate the
view, mark each order expired, clear the view. Without this index, purging requires
scanning all orders — O(total orders).

**Why a sequence counter (not submission timestamp) for FIFO?**
Timestamps may have millisecond granularity — multiple orders can share the same timestamp.
A monotonically increasing sequence counter guarantees unique, deterministic FIFO ordering
regardless of clock resolution.

## Time Complexity

| Operation      | Time Complexity         | Notes                                          |
|----------------|-------------------------|-------------------------------------------------|
| submit         | O(log n)                | PQ offer + TreeMap insert (both O(log n))       |
| cancel         | O(1)                    | HashMap lookup + mark flag + decrement total    |
| fill           | O(1)                    | HashMap lookup + update remaining + maybe mark  |
| getNext        | O(log n) amortized      | PQ peek/poll; may discard stale entries         |
| getOpenQuantity| O(1)                    | Running total (may be stale w.r.t. expiry)      |
| purgeExpired   | O(k + log m)            | k = expired orders, m = distinct expiry buckets |

Where n = orders in the per-symbol PQ, m = distinct expiry timestamps in TreeMap.

## Optimal Solution

```java
import java.util.*;

public class ExecutionQueue {

   private final Map<Integer, Order> ordersById = new HashMap<>();
   private final Map<String, PriorityQueue<Order>> symbolQueues = new HashMap<>();
   private final TreeMap<Long, Set<Integer>> expiryIndex = new TreeMap<>();
   private final Map<String, Integer> openQuantityBySymbol = new HashMap<>();
   private long sequenceCounter = 0;

   public void submit(int orderId, String symbol, Side side, int quantity,
                      int priority, long submissionTime, long ttlMillis) {
      long expirationTime = submissionTime + ttlMillis;
      Order order = new Order(orderId, symbol, side, quantity, priority,
              expirationTime, sequenceCounter++);

      ordersById.put(orderId, order);

      symbolQueues.computeIfAbsent(symbol, k -> new PriorityQueue<>(Order.PRIORITY_COMPARATOR))
              .offer(order);

      expiryIndex.computeIfAbsent(expirationTime, k -> new HashSet<>())
              .add(orderId);

      openQuantityBySymbol.merge(symbol, quantity, Integer::sum);
   }

   public void cancel(int orderId) {
      Order order = ordersById.get(orderId);
      if (order == null || order.isTerminal()) return;

      order.state = OrderState.CANCELLED;
      openQuantityBySymbol.merge(order.symbol, -order.remainingQuantity, Integer::sum);
   }

   public void fill(int orderId, int fillQuantity) {
      Order order = ordersById.get(orderId);
      if (order == null || order.isTerminal()) return;

      int actualFill = Math.min(fillQuantity, order.remainingQuantity);
      order.remainingQuantity -= actualFill;
      openQuantityBySymbol.merge(order.symbol, -actualFill, Integer::sum);

      if (order.remainingQuantity == 0) {
         order.state = OrderState.FILLED;
      } else {
         order.state = OrderState.PARTIALLY_FILLED;
      }
   }

   public Order getNext(String symbol, long currentTimeMillis) {
      PriorityQueue<Order> pq = symbolQueues.get(symbol);
      if (pq == null) return null;

      while (!pq.isEmpty()) {
         Order top = pq.peek();

         // Lazily expire if TTL exceeded
         if (currentTimeMillis >= top.expirationTime && !top.isTerminal()) {
            top.state = OrderState.EXPIRED;
            openQuantityBySymbol.merge(symbol, -top.remainingQuantity, Integer::sum);
         }

         // Skip any terminal order (filled, cancelled, expired)
         if (top.isTerminal()) {
            pq.poll();
            continue;
         }

         return top;
      }
      return null;
   }

   public int getOpenQuantity(String symbol) {
      return openQuantityBySymbol.getOrDefault(symbol, 0);
   }

   public int purgeExpired(long currentTimeMillis) {
      int purgedCount = 0;

      // headMap returns a view of all entries with expiry <= currentTimeMillis
      NavigableMap<Long, Set<Integer>> expired =
              expiryIndex.headMap(currentTimeMillis, true);

      for (Set<Integer> orderIds : expired.values()) {
         for (int orderId : orderIds) {
            Order order = ordersById.get(orderId);
            if (order != null && !order.isTerminal()) {
               order.state = OrderState.EXPIRED;
               openQuantityBySymbol.merge(order.symbol,
                       -order.remainingQuantity, Integer::sum);
               purgedCount++;
            }
         }
      }

      // Clear processed entries from the TreeMap via the view
      expired.clear();
      return purgedCount;
   }

   // -------------------------------------------------------------------
   // Supporting types
   // -------------------------------------------------------------------

   enum OrderState {
      OPEN, PARTIALLY_FILLED, FILLED, CANCELLED, EXPIRED
   }

   static class Order {
      static final Comparator<Order> PRIORITY_COMPARATOR =
              Comparator.comparingInt((Order o) -> o.priority).reversed()
                      .thenComparingLong(o -> o.sequence);

      final int orderId;
      final String symbol;
      final Side side;
      final int originalQuantity;
      final int priority;
      final long expirationTime;
      final long sequence;
      int remainingQuantity;
      OrderState state;

      Order(int orderId, String symbol, Side side, int quantity, int priority,
            long expirationTime, long sequence) {
         this.orderId = orderId;
         this.symbol = symbol;
         this.side = side;
         this.originalQuantity = quantity;
         this.remainingQuantity = quantity;
         this.priority = priority;
         this.expirationTime = expirationTime;
         this.sequence = sequence;
         this.state = OrderState.OPEN;
      }

      boolean isTerminal() {
         return state == OrderState.FILLED
                 || state == OrderState.CANCELLED
                 || state == OrderState.EXPIRED;
      }

      @Override
      public String toString() {
         return String.format("Order{id=%d, sym=%s, side=%s, rem=%d/%d, pri=%d, state=%s}",
                 orderId, symbol, side, remainingQuantity, originalQuantity, priority, state);
      }
   }
}
```

## Discussion Points / Follow-Up Questions

1. **Lazy deletion trade-offs:**
   Lazy deletion means the PQ may hold stale (terminal) entries that consume memory and
   slow down getNext when many consecutive stale entries sit at the top. Mitigations:
   - Periodic purge (purgeExpired) cleans the expiry index; getNext lazily pops stale
     entries from the PQ.
   - Track a staleness ratio (stale entries / total entries). If it exceeds a threshold
     (e.g. 50%), trigger a rebuild of the PQ for that symbol.

2. **getOpenQuantity staleness:**
   The running total does not subtract orders that have expired but haven't been purged
   or encountered by getNext. Options:
   - Accept staleness — caller purges before reading. Simplest.
   - Make getOpenQuantity accept currentTimeMillis and trigger purge internally. Correct
     but couples responsibilities.
   - Maintain a separate per-symbol sorted structure of order expiry times for on-demand
     subtraction. More complex; rarely justified.

3. **PriorityQueue vs. TreeSet for the per-symbol queue:**
   TreeSet (backed by TreeMap) provides O(log n) arbitrary removal, eliminating the need
   for lazy deletion. Trade-offs:
   - TreeSet: O(log n) cancel, O(log n) getNext (first()), O(log n) submit. Deterministic,
     no stale entry accumulation.
   - PriorityQueue: O(1) cancel (mark), O(log n) amortized getNext, O(log n) submit.
     Better constant factors for submit-heavy workloads at the cost of occasional cleanup.
     For an interview, either is acceptable. PQ + lazy deletion is more common in production
     hot paths (e.g. Disruptor-style systems) where cancel rates are moderate.

4. **Thread safety for getNext + fill atomicity:**
   In a real execution engine, getNext returns an order and the engine sends it to a venue.
   Between getNext and the subsequent fill, another thread could cancel the order. To handle:
   - Per-symbol ReentrantLock around getNext + fill.
   - Or optimistic: fill checks state and no-ops if cancelled. Simpler and usually correct
     because a cancel that races with an in-flight execution is handled by the venue.

5. **Memory cleanup of terminal orders:**
   ordersById retains all orders forever. In production, periodically evict terminal orders
   older than a threshold (e.g. 5 minutes post-terminal). Use a secondary time-based
   cleanup sweep or a TTL cache (e.g. Caffeine with expireAfterWrite).

6. **Extension — order amendment (change priority or quantity):**
   Amending priority requires removing from the PQ and re-inserting. With lazy deletion:
   mark old entry as stale, create a new Order with the same orderId but new priority and
   a fresh sequence number, insert into PQ, update ordersById. This preserves O(1) amend
   cost (same as cancel + resubmit).
