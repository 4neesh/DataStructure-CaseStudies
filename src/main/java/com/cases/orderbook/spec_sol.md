# Solution: Order Book

## Problem Recap

Design an order-by-order order book for a trading system that maintains buy (bid) and sell (ask) orders grouped into price levels, supporting efficient updates and queries.

---

## Approach & Data Structure Selection

### Key Observations

1. **Price levels must be sorted** — bids descending, asks ascending. We need a data structure that maintains sorted order with efficient insertion/removal.
2. **Orders within a price level have priority** — lower priority value wins, ties broken by FIFO (arrival order).
3. **Level indexing is positional** (level 0 = best price) — we need efficient index-based access into the sorted structure.
4. **Orders can be modified or deleted by `orderId`** — we need O(1) lookup of any order by its ID.
5. **Price levels must be removed when empty** — aggregate quantity must be maintained.

### Data Structure Choices

| Requirement | Data Structure | Rationale |
|---|---|---|
| Sorted price levels (bids desc, asks asc) | `TreeMap<Double, PriceLevel>` | O(log P) insert/remove/lookup where P = number of price levels. Natural sorting with custom comparators. |
| Positional level access (level 0, 1, ...) | Derived from `TreeMap` iteration | `TreeMap` does not support O(1) index access. We iterate — O(P) worst case, but level 0 is O(1) via `firstEntry()`/`lastEntry()`. |
| Orders within a price level sorted by (priority, arrival) | `TreeMap<OrderKey, Order>` or `PriorityQueue` | `TreeMap` gives O(log N) add/remove per level. PriorityQueue doesn't support efficient removal by ID. TreeMap wins. |
| Fast order lookup by ID | `HashMap<Integer, Order>` | O(1) lookup for `onChange` and `onDelete`. |
| Aggregate quantity per level | `int totalQuantity` field on `PriceLevel` | Updated on add/remove/modify — O(1). |

### Why TreeMap over alternatives?

- **ArrayList (sorted)**: O(log P) search via binary search, but O(P) insertion due to shifting. Bad for frequent adds/removes.
- **LinkedList**: O(P) search. No benefit.
- **Skip List**: Similar complexity to TreeMap, but Java's `ConcurrentSkipListMap` is useful in concurrent scenarios (discussed later).
- **TreeMap**: O(log P) for all operations, natural fit for sorted key sets, built into Java stdlib.

### Composite Key for Order Priority

Orders within a price level must be sorted by `(priority, arrivalSequence)`. We define a composite key:

```
OrderKey = (priority, sequenceNumber)
```

Where `sequenceNumber` is a monotonically increasing counter assigned on `onAdd`. This guarantees FIFO among equal-priority orders and gives a total ordering.

---

## Complexity Analysis

Let:
- **P** = number of distinct price levels on one side
- **N** = number of orders at a given price level

| Operation | Time Complexity | Explanation |
|---|---|---|
| `onAdd` | O(log P + log N) | TreeMap insert into price-level map + TreeMap insert into level's order map |
| `onDelete` | O(log P + log N) | HashMap lookup O(1), remove from level O(log N), possibly remove level O(log P) |
| `onChange` | O(log P + log N) | Delete + re-add (price/priority may change) |
| `getBidPrice(level)` / `getAskPrice(level)` | O(level) | Iterate sorted keys; O(1) for level 0 |
| `getBidQuantity(level)` / `getAskQuantity(level)` | O(level) | Same as above — find the level, then O(1) quantity read |

### Space Complexity

- O(total orders) for the order map
- O(P) for price level structures on each side
- Overall: **O(total orders)**

### Trade-off: Positional Access

`TreeMap` does not support O(1) index-based access. Alternatives:
- **Indexed skip list or order-statistic tree**: O(log P) positional access, but not in Java stdlib — requires custom implementation.
- **ArrayList mirror**: Maintain a sorted ArrayList alongside the TreeMap for O(1) index access, but O(P) insertion cost.

For a typical order book where queries for levels 0-5 dominate (best bid/ask, top of book), the O(level) cost is effectively O(1) in practice. This is an acceptable trade-off.

---

## Design

```
OrderBook
├── bids: TreeMap<Double, PriceLevel>  (descending key order)
├── asks: TreeMap<Double, PriceLevel>  (ascending key order — natural order)
├── orderMap: HashMap<Integer, Order>  (orderId -> Order)
└── sequenceCounter: int              (monotonic counter for FIFO tiebreaking)

PriceLevel
├── price: double
├── totalQuantity: int
└── orders: TreeMap<OrderKey, Order>   (sorted by priority, then arrival)

Order
├── orderId: int
├── side: Side
├── quantity: int
├── price: double
├── priority: int
└── sequenceNumber: int

OrderKey
├── priority: int
└── sequenceNumber: int
```

---

## Step-by-Step Walkthrough

### `onAdd(orderId, side, quantity, price, priority)`

1. Assign `sequenceNumber = sequenceCounter++`.
2. Create `Order` object.
3. Put into `orderMap` by `orderId`.
4. Look up (or create) the `PriceLevel` in the appropriate side's `TreeMap`.
5. Insert the order into the `PriceLevel`'s order `TreeMap` using `OrderKey(priority, sequenceNumber)`.
6. Increment `PriceLevel.totalQuantity` by `quantity`.

### `onDelete(orderId)`

1. Look up the `Order` in `orderMap`. Remove it.
2. Find the `PriceLevel` in the appropriate side's `TreeMap`.
3. Remove the order from the `PriceLevel`'s order `TreeMap`.
4. Decrement `PriceLevel.totalQuantity` by `order.quantity`.
5. If `totalQuantity == 0` (or `orders` is empty), remove the `PriceLevel` from the side's `TreeMap`.

### `onChange(orderId, side, quantity, price, priority)`

1. Call `onDelete(orderId)` to cleanly remove the old order.
2. Call `onAdd(orderId, side, quantity, price, priority)` to re-insert with new values.

**Note**: This resets the FIFO position. If the spec required preserving FIFO on quantity-only changes, we would handle that as a special case (update in-place without reassigning sequence number). The spec states "qty, price, priority may change", so a full re-insert is the safest approach.

### `getBidPrice(level)` / `getAskPrice(level)`

1. Iterate the bid/ask `TreeMap` keys to the `level`-th entry.
2. Return the price.
3. Throw or return a sentinel if level is out of range.

### `getBidQuantity(level)` / `getAskQuantity(level)`

1. Same iteration as above to find the `PriceLevel`.
2. Return `PriceLevel.totalQuantity`.

---

## Edge Cases

| Case | Handling |
|---|---|
| `onDelete` for non-existent order | No-op or throw. Implementation below throws `IllegalArgumentException`. |
| `onChange` that moves an order to a different side | Handled naturally — delete from old side, add to new side. |
| `onChange` that moves an order to a different price | Old price level may become empty and gets removed. |
| Query for a level that doesn't exist | Throw `IllegalArgumentException`. |
| Multiple orders at the same price and priority | FIFO via `sequenceNumber` guarantees deterministic ordering. |
| Price represented as `double` | Floating point equality is used as map keys. In production, `BigDecimal` or `long` (price in cents/ticks) would be safer. Acceptable per spec. |

---

## Java Implementation

```java
import java.util.*;

enum Side {
    BUY,
    SELL
}

class OrderBook {

    // --- Inner classes ---

    private static class OrderKey implements Comparable<OrderKey> {
        final int priority;
        final int sequenceNumber;

        OrderKey(int priority, int sequenceNumber) {
            this.priority = priority;
            this.sequenceNumber = sequenceNumber;
        }

        @Override
        public int compareTo(OrderKey other) {
            int cmp = Integer.compare(this.priority, other.priority);
            if (cmp != 0) return cmp;
            return Integer.compare(this.sequenceNumber, other.sequenceNumber);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof OrderKey)) return false;
            OrderKey that = (OrderKey) o;
            return priority == that.priority && sequenceNumber == that.sequenceNumber;
        }

        @Override
        public int hashCode() {
            return Objects.hash(priority, sequenceNumber);
        }
    }

    private static class Order {
        final int orderId;
        Side side;
        int quantity;
        double price;
        int priority;
        int sequenceNumber;
        OrderKey key;

        Order(int orderId, Side side, int quantity, double price, int priority, int sequenceNumber) {
            this.orderId = orderId;
            this.side = side;
            this.quantity = quantity;
            this.price = price;
            this.priority = priority;
            this.sequenceNumber = sequenceNumber;
            this.key = new OrderKey(priority, sequenceNumber);
        }
    }

    private static class PriceLevel {
        final double price;
        int totalQuantity;
        final TreeMap<OrderKey, Order> orders = new TreeMap<>();

        PriceLevel(double price) {
            this.price = price;
            this.totalQuantity = 0;
        }

        void addOrder(Order order) {
            orders.put(order.key, order);
            totalQuantity += order.quantity;
        }

        void removeOrder(Order order) {
            orders.remove(order.key);
            totalQuantity -= order.quantity;
        }

        boolean isEmpty() {
            return orders.isEmpty();
        }
    }

    // --- Fields ---

    // Bids: highest price first (descending)
    private final TreeMap<Double, PriceLevel> bids = new TreeMap<>(Comparator.reverseOrder());
    // Asks: lowest price first (ascending / natural order)
    private final TreeMap<Double, PriceLevel> asks = new TreeMap<>();
    // Fast lookup by orderId
    private final HashMap<Integer, Order> orderMap = new HashMap<>();
    // Monotonic counter for FIFO tiebreaking
    private int sequenceCounter = 0;

    // --- Price level queries ---

    public double getBidPrice(int level) {
        return getLevelPrice(bids, level);
    }

    public double getAskPrice(int level) {
        return getLevelPrice(asks, level);
    }

    public int getBidQuantity(int level) {
        return getLevelQuantity(bids, level);
    }

    public int getAskQuantity(int level) {
        return getLevelQuantity(asks, level);
    }

    private double getLevelPrice(TreeMap<Double, PriceLevel> side, int level) {
        return getNthLevel(side, level).price;
    }

    private int getLevelQuantity(TreeMap<Double, PriceLevel> side, int level) {
        return getNthLevel(side, level).totalQuantity;
    }

    private PriceLevel getNthLevel(TreeMap<Double, PriceLevel> side, int level) {
        if (level < 0 || level >= side.size()) {
            throw new IllegalArgumentException("Level " + level + " does not exist. Side has " + side.size() + " levels.");
        }
        Iterator<PriceLevel> it = side.values().iterator();
        for (int i = 0; i < level; i++) {
            it.next();
        }
        return it.next();
    }

    // --- Order updates ---

    public void onAdd(int orderId, Side side, int quantity, double price, int priority) {
        if (orderMap.containsKey(orderId)) {
            throw new IllegalArgumentException("Order " + orderId + " already exists.");
        }

        int seq = sequenceCounter++;
        Order order = new Order(orderId, side, quantity, price, priority, seq);
        orderMap.put(orderId, order);

        TreeMap<Double, PriceLevel> sideMap = getSideMap(side);
        PriceLevel priceLevel = sideMap.computeIfAbsent(price, PriceLevel::new);
        priceLevel.addOrder(order);
    }

    public void onChange(int orderId, Side side, int quantity, double price, int priority) {
        if (!orderMap.containsKey(orderId)) {
            throw new IllegalArgumentException("Order " + orderId + " does not exist.");
        }
        onDelete(orderId);
        onAdd(orderId, side, quantity, price, priority);
    }

    public void onDelete(int orderId) {
        Order order = orderMap.remove(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Order " + orderId + " does not exist.");
        }

        TreeMap<Double, PriceLevel> sideMap = getSideMap(order.side);
        PriceLevel priceLevel = sideMap.get(order.price);
        if (priceLevel != null) {
            priceLevel.removeOrder(order);
            if (priceLevel.isEmpty()) {
                sideMap.remove(order.price);
            }
        }
    }

    private TreeMap<Double, PriceLevel> getSideMap(Side side) {
        return side == Side.BUY ? bids : asks;
    }
}
```

---

## Adapting for Multithreaded Requirements

In a multithreaded environment where multiple threads may read and write the order book concurrently, the single-threaded implementation above will produce data races and corrupt state.

### Strategy 1: Coarse-Grained Locking (Simple, Correct)

Wrap the entire `OrderBook` in a single `ReentrantReadWriteLock`:

- **Read lock** for all query methods (`getBidPrice`, `getAskPrice`, `getBidQuantity`, `getAskQuantity`).
- **Write lock** for all mutation methods (`onAdd`, `onChange`, `onDelete`).

```java
import java.util.concurrent.locks.ReentrantReadWriteLock;

class ThreadSafeOrderBook {
    private final OrderBook book = new OrderBook();
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();

    public double getBidPrice(int level) {
        rwLock.readLock().lock();
        try {
            return book.getBidPrice(level);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    // ... same pattern for getAskPrice, getBidQuantity, getAskQuantity ...

    public void onAdd(int orderId, Side side, int quantity, double price, int priority) {
        rwLock.writeLock().lock();
        try {
            book.onAdd(orderId, side, quantity, price, priority);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    // ... same pattern for onChange, onDelete ...
}
```

**Pros**: Simple, correct, easy to reason about.
**Cons**: Write operations are fully serialized. Read operations block during writes. Contention grows with thread count.

**When to use**: Low-to-moderate contention. When correctness is paramount and throughput requirements are modest (e.g., <100K operations/sec).

### Strategy 2: Per-Side Locking (Moderate Concurrency)

Since bids and asks are independent data structures, use two separate locks:

```java
private final ReentrantReadWriteLock bidLock = new ReentrantReadWriteLock();
private final ReentrantReadWriteLock askLock = new ReentrantReadWriteLock();
```

- `onAdd`/`onDelete` only acquires the lock for the relevant side.
- `onChange` that moves an order across sides must acquire both locks (always in the same order to prevent deadlock — e.g., bid lock first, then ask lock).
- `orderMap` becomes a `ConcurrentHashMap`.

**Pros**: Doubles throughput when bid and ask traffic is balanced.
**Cons**: `onChange` across sides is still serialized. More complex deadlock avoidance logic.

### Strategy 3: Striped Locking by Price (Fine-Grained)

Partition price levels into stripes (e.g., 64 lock stripes) and hash the price to a stripe:

```java
private final ReentrantReadWriteLock[] bidStripes = new ReentrantReadWriteLock[64];
private final ReentrantReadWriteLock[] askStripes = new ReentrantReadWriteLock[64];

private ReentrantReadWriteLock getStripe(ReentrantReadWriteLock[] stripes, double price) {
    int index = (Double.hashCode(price) & 0x7FFFFFFF) % stripes.length;
    return stripes[index];
}
```

**Pros**: High parallelism for operations on different price levels.
**Cons**: Operations that span multiple price levels (like `onChange` with price change, or level queries that iterate) require acquiring multiple stripe locks. Significantly more complex.

---

## Adapting for Highly Concurrent Requirements

For ultra-low-latency, high-throughput trading systems (millions of operations/sec), lock-based approaches become a bottleneck. The following patterns are used in production trading systems:

### Pattern 1: Single-Writer with Lock-Free Reads (LMAX Disruptor Style)

The most common architecture in high-frequency trading:

```
Market Data Feed (single thread)
        │
        ▼
   Ring Buffer (Disruptor)
        │
        ▼
   OrderBook Processor (single writer thread)
        │
        ▼
   Immutable Snapshot published to readers
```

- **Single writer thread** processes all mutations sequentially — no locks needed for writes.
- **Readers** access an immutable snapshot or a versioned copy — no locks needed for reads.
- The ring buffer (Disruptor pattern) provides wait-free hand-off between the feed thread and the processor thread.

```java
class LockFreeOrderBook {
    // Writer thread updates this; readers see a consistent snapshot
    private volatile OrderBookSnapshot currentSnapshot;

    // Only called by the single writer thread
    public void processEvent(OrderEvent event) {
        // mutate internal state (no locks — single writer)
        applyToInternalState(event);
        // publish immutable snapshot atomically
        currentSnapshot = buildSnapshot();
    }

    // Called by any reader thread — lock-free
    public OrderBookSnapshot getSnapshot() {
        return currentSnapshot; // volatile read — guaranteed visibility
    }
}
```

**Pros**: Zero contention. Writes are O(1) amortized. Reads never block. Deterministic latency.
**Cons**: Readers see a slightly stale snapshot (one event behind at most). Not suitable if readers must see the absolute latest state.

### Pattern 2: Copy-on-Write with Immutable Snapshots

For scenarios where reads vastly outnumber writes:

```java
class CopyOnWriteOrderBook {
    private final AtomicReference<ImmutableOrderBook> bookRef =
        new AtomicReference<>(ImmutableOrderBook.empty());

    public void onAdd(int orderId, Side side, int quantity, double price, int priority) {
        ImmutableOrderBook current, updated;
        do {
            current = bookRef.get();
            updated = current.withOrderAdded(orderId, side, quantity, price, priority);
        } while (!bookRef.compareAndSet(current, updated));
    }

    // Readers get a consistent, immutable view — no locks
    public ImmutableOrderBook snapshot() {
        return bookRef.get();
    }
}
```

**Pros**: Reads are truly lock-free and always consistent. No possibility of seeing partial updates.
**Cons**: Every write allocates a new structure. High GC pressure. CAS retry loop can degrade under heavy write contention. Only viable if writes are infrequent relative to reads.

### Pattern 3: Partitioned Order Books

For extremely high throughput, partition by instrument/symbol:

```java
class PartitionedOrderBookSystem {
    private final OrderBook[] partitions;
    private final int partitionCount;

    PartitionedOrderBookSystem(int partitionCount) {
        this.partitionCount = partitionCount;
        this.partitions = new OrderBook[partitionCount];
        for (int i = 0; i < partitionCount; i++) {
            partitions[i] = new OrderBook();
        }
    }

    // Each partition is single-threaded — no locks
    // Route by instrument/symbol hash
    public OrderBook getPartition(String symbol) {
        int idx = (symbol.hashCode() & 0x7FFFFFFF) % partitionCount;
        return partitions[idx];
    }
}
```

Each partition runs on its own thread. Cross-partition operations (rare) use message passing.

### Summary: Concurrency Strategy Selection

| Throughput Need | Strategy | Latency Profile |
|---|---|---|
| < 100K ops/sec | `ReentrantReadWriteLock` (coarse) | Microseconds, occasional spikes |
| 100K–1M ops/sec | Per-side or striped locking | Low microseconds |
| 1M–10M ops/sec | Single-writer + Disruptor | Sub-microsecond, deterministic |
| 10M+ ops/sec | Partitioned, single-writer per partition | Sub-microsecond, linear scaling |

### Key Principles for Concurrent Order Books

1. **Minimize shared mutable state** — the less state threads share, the less contention.
2. **Prefer mechanical sympathy** — cache-line alignment, avoid false sharing, use primitive arrays over boxed collections.
3. **Avoid allocation on the hot path** — pre-allocate, use object pools, avoid autoboxing.
4. **Measure, don't guess** — use JMH benchmarks and profilers (async-profiler) to find actual bottlenecks.
5. **Determinism over throughput** — in trading, predictable latency (low jitter) often matters more than raw throughput.
