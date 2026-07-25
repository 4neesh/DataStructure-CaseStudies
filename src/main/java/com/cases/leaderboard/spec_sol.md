# Solution: Real-Time P&L Leaderboard

## High-Level Summary

Nested HashMaps track per-trader, per-instrument position state with O(1) lookups.
A reverse index (instrument -> set of traderIds) enables efficient fan-out of market price
updates to all holders. A TreeMap keyed by P&L value maintains a live sorted ranking for
O(k) top-K queries. Fill history stored per trader-instrument pair enables correct position
reconstruction on the rare bust operation. The key design tension is between frequent
market price writes (requiring TreeMap rank updates for all holders) and fast leaderboard
reads.

**Pattern**: Stateful aggregation, multi-structure coordination (HashMap + TreeMap), ranked
queries, reverse indexing for fan-out.

## Clarifying Q&A

**Q: How is average cost basis calculated when adding to a position?**
A: Blended average. If holding 100 shares at avg cost $10, and buying 50 more at $12:
newAvgCost = (100 * 10 + 50 * 12) / 150 = $10.67.

**Q: What happens when a position reduces (partial close)?**
A: Average cost basis does not change. Selling 30 of a 150-share long position leaves
120 shares at the same avgCost.

**Q: What happens when a position flips through zero (long to short)?**
A: The closing portion uses the existing avgCost for P&L. The excess quantity starts a new
position at the fill price. Example: long 100 @ avg $10, sell 150 @ $12 -> close 100
(realize P&L), open short 50 @ avgCost $12.

**Q: How many traders? How many instruments?**
A: 50-500 traders. 1,000-10,000 instruments. A single instrument may be held by many
traders.

**Q: How frequent are market price updates vs. leaderboard queries?**
A: Market updates: thousands per second per instrument. Leaderboard queries: every few
seconds at most. getPnL: frequently, must be O(1).

**Q: Can a fill be busted at any time, even if subsequent fills have occurred?**
A: Yes. The bust must correctly unwind the position as if the busted fill never happened.
This requires replaying the remaining fills to reconstruct position and cost basis.

**Q: Is thread safety required?**
A: Not for core design. Discuss how you would isolate market data writes from leaderboard
reads if time permits.

## System Characteristics

| Dimension            | Profile                                                |
|----------------------|--------------------------------------------------------|
| Write frequency      | Very high (market price updates dominate)              |
| Read frequency       | getPnL: high (O(1) required). getTopTraders: moderate  |
| Priority             | **Write-heavy**, but reads must stay fast               |
| Mutation             | Heavy — every tick mutates P&L for all holders          |
| Key tension          | Market updates fan out to O(holders) TreeMap mutations  |

## Data Structure Design

```
HashMap<String, TraderState>                 — O(1) per-trader lookup
  |
  +-- HashMap<String, PositionState>         — per-instrument position (avgCost, netQty)
  +-- HashMap<String, List<Long>>            — per-instrument fill ID list (for bust replay)
  +-- double totalPnL                        — eagerly maintained aggregate

HashMap<String, Double>                      — current market prices by instrument
HashMap<String, Set<String>>                 — instrument -> holder traderIds (reverse index)
TreeMap<Double, LinkedHashSet<String>>       — P&L -> traderIds (sorted ranking, descending)
HashMap<Long, Fill>                          — fill archive for bust lookups
```

**Why eager P&L maintenance (not lazy recompute on query)?**
getPnL is called frequently and must be O(1). Lazy recompute would be O(instruments held)
per call. Eager maintenance pays O(holders) per market tick but gives O(1) reads.

**Why a reverse index (instrument -> traderIds)?**
Without it, updateMarketPrice would need to scan all traders to find holders — O(total
traders). The reverse index narrows the fan-out to O(holders of that instrument).

**Why TreeMap for ranking (not sort-on-demand)?**
With 50-500 traders, sorting on demand via Arrays.sort is O(t log t) ~ O(500 * 9) ~ 4500
ops per leaderboard query. This is fast enough in practice, and a valid alternative. The
TreeMap approach gives O(k) top-K retrieval and incrementally maintains the ranking during
writes. Either approach is acceptable; the TreeMap is preferred when leaderboard reads are
more frequent or latency-sensitive.

**Why replay fills on bust (not simple reversal)?**
Reversing a fill by applying the opposite trade does not correctly unwind average cost
basis. Example: buy 100@10, buy 50@12 -> avgCost 10.67. Busting the first fill should
leave 50@12, but a simple "sell 100@10" from position 150 would leave 50@10.67. Replaying
the remaining fills from scratch correctly reconstructs the position.

## Time Complexity

| Operation         | Time Complexity         | Notes                                      |
|-------------------|-------------------------|--------------------------------------------|
| recordFill        | O(log t)                | Position update + TreeMap rank update       |
| updateMarketPrice | O(h * log t)            | h = holders, each updates P&L + rank       |
| getPnL            | O(1)                    | Eagerly maintained                          |
| getPosition       | O(1)                    | Direct HashMap lookup                       |
| getTopTraders     | O(k)                    | Iterate TreeMap descending, collect k       |
| bustFill          | O(f * log t)            | f = fills for that trader-instrument pair   |

Where t = number of distinct P&L values in ranking, h = traders holding the instrument,
f = fills for the specific (trader, instrument) pair being replayed.

## Optimal Solution

```java
import java.util.*;

public class PnLLeaderboard {

    private final Map<String, TraderState> traders = new HashMap<>();
    private final Map<String, Double> marketPrices = new HashMap<>();
    private final Map<String, Set<String>> instrumentToTraders = new HashMap<>();
    private final TreeMap<Double, LinkedHashSet<String>> pnlRanking = new TreeMap<>(Comparator.reverseOrder());
    private final Map<Long, Fill> fillHistory = new HashMap<>();

    public void recordFill(long fillId, String traderId, String instrument,
                           Side side, int quantity, double price) {
        Fill fill = new Fill(fillId, traderId, instrument, side, quantity, price);
        fillHistory.put(fillId, fill);

        TraderState trader = traders.computeIfAbsent(traderId, k -> new TraderState(traderId));
        double oldPnL = trader.totalPnL;

        // Track fill for potential future bust
        trader.fillsByInstrument
              .computeIfAbsent(instrument, k -> new ArrayList<>())
              .add(fillId);

        // Apply position and P&L change
        double marketPrice = getMarketPrice(instrument);
        applyFillToPosition(trader, instrument, side, quantity, price, marketPrice);

        // Update reverse index
        instrumentToTraders.computeIfAbsent(instrument, k -> new HashSet<>()).add(traderId);

        // Update ranking
        updateRanking(traderId, oldPnL, trader.totalPnL);
    }

    public void updateMarketPrice(String instrument, double price) {
        double oldPrice = marketPrices.getOrDefault(instrument, 0.0);
        marketPrices.put(instrument, price);

        Set<String> holders = instrumentToTraders.get(instrument);
        if (holders == null) return;

        double priceDelta = price - oldPrice;

        for (String traderId : holders) {
            TraderState trader = traders.get(traderId);
            if (trader == null) continue;

            PositionState pos = trader.positions.get(instrument);
            if (pos == null || pos.netQuantity == 0) continue;

            double oldPnL = trader.totalPnL;
            // P&L delta = position * price change. No need to recompute from scratch.
            trader.totalPnL += pos.netQuantity * priceDelta;
            updateRanking(traderId, oldPnL, trader.totalPnL);
        }
    }

    public double getPnL(String traderId) {
        TraderState trader = traders.get(traderId);
        return trader == null ? 0.0 : trader.totalPnL;
    }

    public int getPosition(String traderId, String instrument) {
        TraderState trader = traders.get(traderId);
        if (trader == null) return 0;
        PositionState pos = trader.positions.get(instrument);
        return pos == null ? 0 : pos.netQuantity;
    }

    public List<String> getTopTraders(int k) {
        List<String> result = new ArrayList<>(k);
        for (Map.Entry<Double, LinkedHashSet<String>> entry : pnlRanking.entrySet()) {
            for (String traderId : entry.getValue()) {
                result.add(traderId);
                if (result.size() == k) return result;
            }
        }
        return result;
    }

    public void bustFill(long fillId) {
        Fill fill = fillHistory.remove(fillId);
        if (fill == null) return;

        TraderState trader = traders.get(fill.traderId);
        if (trader == null) return;

        double oldPnL = trader.totalPnL;
        String instrument = fill.instrument;

        // Remove this fill from the trader's fill list for this instrument
        List<Long> fills = trader.fillsByInstrument.get(instrument);
        if (fills != null) {
            fills.remove(Long.valueOf(fillId));
        }

        // Recompute position for this instrument from remaining fills
        recomputePosition(trader, instrument);

        // Clean up reverse index if position is now zero
        PositionState pos = trader.positions.get(instrument);
        if (pos == null || pos.netQuantity == 0) {
            trader.positions.remove(instrument);
            Set<String> holders = instrumentToTraders.get(instrument);
            if (holders != null) {
                holders.remove(fill.traderId);
                if (holders.isEmpty()) instrumentToTraders.remove(instrument);
            }
        }

        updateRanking(fill.traderId, oldPnL, trader.totalPnL);
    }

    // -------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------

    private double getMarketPrice(String instrument) {
        return marketPrices.getOrDefault(instrument, 0.0);
    }

    private void applyFillToPosition(TraderState trader, String instrument,
                                     Side side, int quantity, double price,
                                     double marketPrice) {
        PositionState pos = trader.positions
                .computeIfAbsent(instrument, k -> new PositionState());

        int signedQty = side == Side.BUY ? quantity : -quantity;
        int oldPosition = pos.netQuantity;

        // Remove old unrealized P&L contribution for this instrument
        double oldUnrealized = oldPosition * (marketPrice - pos.avgCost);

        if (isSameDirection(oldPosition, signedQty)) {
            // Adding to existing position — blend cost basis
            double oldCost = pos.avgCost * Math.abs(oldPosition);
            double addedCost = price * quantity;
            int newAbsPosition = Math.abs(oldPosition) + quantity;
            pos.avgCost = newAbsPosition == 0 ? 0.0
                    : (oldCost + addedCost) / newAbsPosition;
            pos.netQuantity = oldPosition + signedQty;
        } else {
            // Reducing or flipping position
            int closeQty = Math.min(quantity, Math.abs(oldPosition));
            int excessQty = quantity - closeQty;
            pos.netQuantity = oldPosition + signedQty;

            if (excessQty > 0) {
                // Position flipped — reset cost basis to fill price
                pos.avgCost = price;
            }
            // If only reducing (no flip), avgCost stays unchanged
        }

        // Add new unrealized P&L contribution
        double newUnrealized = pos.netQuantity * (marketPrice - pos.avgCost);
        trader.totalPnL += (newUnrealized - oldUnrealized);
    }

    private boolean isSameDirection(int oldPosition, int signedQty) {
        return (oldPosition >= 0 && signedQty > 0)
            || (oldPosition <= 0 && signedQty < 0);
    }

    /**
     * Recompute position and P&L for a (trader, instrument) pair by replaying
     * all remaining fills. Called on bust to correctly unwind cost basis.
     */
    private void recomputePosition(TraderState trader, String instrument) {
        double marketPrice = getMarketPrice(instrument);

        // Remove current instrument's P&L contribution
        PositionState currentPos = trader.positions.get(instrument);
        if (currentPos != null) {
            trader.totalPnL -= currentPos.netQuantity * (marketPrice - currentPos.avgCost);
        }

        // Rebuild position from remaining fills
        PositionState rebuilt = new PositionState();
        List<Long> fills = trader.fillsByInstrument.get(instrument);

        if (fills != null && !fills.isEmpty()) {
            for (long fid : fills) {
                Fill f = fillHistory.get(fid);
                if (f == null) continue;

                int signedQty = f.side == Side.BUY ? f.quantity : -f.quantity;
                int oldPosition = rebuilt.netQuantity;

                if (isSameDirection(oldPosition, signedQty)) {
                    double oldCost = rebuilt.avgCost * Math.abs(oldPosition);
                    double addedCost = f.price * f.quantity;
                    int newAbsPosition = Math.abs(oldPosition) + f.quantity;
                    rebuilt.avgCost = newAbsPosition == 0 ? 0.0
                            : (oldCost + addedCost) / newAbsPosition;
                    rebuilt.netQuantity = oldPosition + signedQty;
                } else {
                    int closeQty = Math.min(f.quantity, Math.abs(oldPosition));
                    int excessQty = f.quantity - closeQty;
                    rebuilt.netQuantity = oldPosition + signedQty;
                    if (excessQty > 0) {
                        rebuilt.avgCost = f.price;
                    }
                }
            }

            trader.positions.put(instrument, rebuilt);
            trader.totalPnL += rebuilt.netQuantity * (marketPrice - rebuilt.avgCost);
        } else {
            trader.positions.remove(instrument);
            if (fills != null) trader.fillsByInstrument.remove(instrument);
        }
    }

    private void updateRanking(String traderId, double oldPnL, double newPnL) {
        // Remove from old P&L bucket
        LinkedHashSet<String> oldBucket = pnlRanking.get(oldPnL);
        if (oldBucket != null) {
            oldBucket.remove(traderId);
            if (oldBucket.isEmpty()) pnlRanking.remove(oldPnL);
        }
        // Insert into new P&L bucket
        pnlRanking.computeIfAbsent(newPnL, k -> new LinkedHashSet<>()).add(traderId);
    }

    // -------------------------------------------------------------------
    // Supporting types
    // -------------------------------------------------------------------

    private static class TraderState {
        final String traderId;
        final Map<String, PositionState> positions = new HashMap<>();
        final Map<String, List<Long>> fillsByInstrument = new HashMap<>();
        double totalPnL = 0.0;

        TraderState(String traderId) {
            this.traderId = traderId;
        }
    }

    private static class PositionState {
        int netQuantity = 0;
        double avgCost = 0.0;
    }

    private static class Fill {
        final long fillId;
        final String traderId;
        final String instrument;
        final Side side;
        final int quantity;
        final double price;

        Fill(long fillId, String traderId, String instrument,
             Side side, int quantity, double price) {
            this.fillId = fillId;
            this.traderId = traderId;
            this.instrument = instrument;
            this.side = side;
            this.quantity = quantity;
            this.price = price;
        }
    }
}
```

## Discussion Points / Follow-Up Questions

1. **Eager vs. lazy P&L maintenance — the core trade-off:**
    - **Eager (implemented above):** updateMarketPrice fans out to all holders, updating
      their P&L and the TreeMap. Cost: O(h * log t) per tick. Benefit: getPnL is O(1),
      getTopTraders is O(k).
    - **Lazy alternative:** Store positions and market prices separately. On getPnL,
      iterate the trader's instruments and compute P&L on the fly — O(instruments held).
      On getTopTraders, recompute all traders' P&L and sort — O(T * I) where T = traders,
      I = avg instruments per trader.
    - **When to choose which:** Eager suits dashboards where P&L is polled per-second per
      trader. Lazy suits batch reporting where leaderboard is queried infrequently.
    - With 500 traders and ~50 instruments per trader, lazy getTopTraders is O(25,000) —
      still fast enough for periodic queries. Discuss which fits the stated workload.

2. **Floating-point precision for TreeMap keys:**
   Using `double` as a TreeMap key is technically correct (Double.compare is a total order)
   but accumulated floating-point drift means P&L values are not exact. The updateRanking
   method uses the exact stored `trader.totalPnL` field for both removal and insertion,
   so internal consistency is maintained. In production, use fixed-point arithmetic (long
   representing basis points or micro-dollars) for deterministic comparisons.

3. **Cost of updateMarketPrice with TreeMap:**
   With 500 traders holding an instrument, each tick causes up to 500 TreeMap remove +
   insert operations. At O(log 500) ~ 9 per op, that's ~9,000 tree operations per tick.
   At 1,000 ticks/sec, this is ~9M TreeMap ops/sec — feasible on modern hardware but a
   potential bottleneck. Mitigations:
    - Batch market updates: accumulate price changes, update P&L/ranking once per batch.
    - Dirty-flag approach: mark ranking as stale on market updates, rebuild on
      getTopTraders. Eliminates per-tick TreeMap churn.
    - Use a simpler ranking: keep an unsorted list of traders and sort on demand for
      getTopTraders (O(T log T) per query, but zero per-tick ranking cost).

4. **bustFill correctness — why simple reversal fails:**
   Average cost basis is path-dependent. Removing a fill from the middle of the sequence
   changes the cost basis for all subsequent fills. The only correct approach is to replay
   the remaining fills in order. This is O(f) per bust where f = fills for that
   (trader, instrument) pair. Since busts are rare, this cost is acceptable.

5. **Thread safety for market data + leaderboard:**
   Market updates and leaderboard reads contend on the same TraderState and TreeMap. Options:
    - ReadWriteLock on the TreeMap: market updates take write lock, getTopTraders takes
      read lock. Simple but serializes all market updates.
    - Per-trader lock + snapshot ranking: update P&L under per-trader lock, rebuild ranking
      atomically on demand.
    - Copy-on-write ranking: maintain an immutable snapshot of the ranking, rebuild
      periodically. Reads are lock-free; writes batch into a new snapshot.

6. **Extension — realized P&L tracking:**
   The current design tracks only unrealized P&L. To add realized P&L (profit locked in
   when closing a position), track cumulativeRealizedPnL on TraderState. When a fill
   reduces a position, compute realizedPnL = closedQuantity * (fillPrice - avgCost) for
   longs (inverted for shorts) and add to the cumulative total.
