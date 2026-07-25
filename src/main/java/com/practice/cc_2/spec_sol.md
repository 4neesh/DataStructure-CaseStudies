# Solution: Real-Time P&L Aggregator

## High-Level Summary

This is a **stateful aggregation** problem with **write-heavy market ticks** and **read-heavy queries**. The key insight is that market ticks are far more frequent than position updates, so the system must propagate price changes to all affected positions efficiently without recomputing everything from scratch.

The ideal solution uses **multi-structure coordination**: a HashMap for O(1) position lookup, a reverse index from instrument → all desks holding it (for fan-out on ticks), and a maintained running total for desk-level and firm-level P&L to avoid re-aggregation on every query.

## Priority

- **Write priority**: Market tick ingestion (hot path). Must be fast — O(D) where D is the number of desks holding the instrument, not O(total positions).
- **Read priority**: `getDeskPnl()` and `getFirmPnl()` are queried frequently by risk dashboards — should be O(1).
- **`getTopDesks(n)`** is queried less frequently (e.g., every few seconds) — O(D log N) is acceptable.

## Expected Clarifying Questions from Candidate

- How frequently do market ticks arrive vs. position updates? (Ticks are 100x–1000x more frequent)
- Can a single instrument be held by multiple desks? (Yes)
- Is P&L always unrealized, or do we need realized P&L? (Unrealized only for this problem)
- Do we need thread safety? (Out of scope for initial design, but bonus points for discussing)
- Can positions have zero quantity? (Treat as still active; only `onPositionClose` removes)

## Ideal Data Structures

1. **`HashMap<String, HashMap<String, Position>>`** — instrumentId → deskId → Position. Allows O(1) lookup of a specific position and O(D) fan-out when a tick arrives for an instrument.

2. **`HashMap<String, HashMap<String, Position>>`** — deskId → instrumentId → Position. Second index for desk-level queries. Same Position objects (shared references).

3. **`HashMap<String, Double>`** — deskId → cached desk P&L total. Updated incrementally on each tick or position update.

4. **`double firmPnl`** — single running total, updated incrementally.

5. **`HashMap<String, Double>`** — instrumentId → latest market price.

The critical design decision is **maintaining cached aggregates** (desk P&L, firm P&L) and updating them incrementally rather than recomputing. When a market tick arrives:
- Look up all positions for that instrument (across desks)
- For each position, compute the P&L delta = quantity × (newPrice − oldPrice)
- Update the cached desk P&L and firm P&L by the delta

## Time Complexities

| Operation | Complexity | Notes |
|-----------|-----------|-------|
| `onMarketTick` | **O(D)** | D = number of desks holding this instrument. Iterate and update deltas. |
| `onPositionUpdate` | **O(1)** | Update position, recalculate delta, update desk and firm caches. |
| `onPositionClose` | **O(1)** | Remove position, subtract its P&L from desk and firm caches. |
| `getPnl(inst, desk)` | **O(1)** | Direct HashMap lookup, compute from stored position + cached price. |
| `getDeskPnl(desk)` | **O(1)** | Return cached desk total. |
| `getFirmPnl()` | **O(1)** | Return cached firm total. |
| `getTopDesks(n)` | **O(D log N)** | Use a min-heap of size N, iterate over all desks. D = total desks. |

## Key Design Decisions a Strong Candidate Will Discuss

1. **Incremental aggregation vs. recomputation**: Recomputing desk P&L on every query would be O(instruments per desk) per query — unacceptable at tick rates. Incremental delta-based updates make queries O(1).

2. **Dual indexing**: Indexing by both instrumentId and deskId is necessary. Instrument-first for tick fan-out, desk-first for desk queries.

3. **Shared Position references**: Both maps should point to the same Position objects to avoid synchronization issues.

4. **`getTopDesks` trade-off**: A candidate might propose maintaining a sorted structure (TreeMap) for top desks. This adds O(log D) to every tick update (desk P&L changes). Since `getTopDesks` is infrequent, a partial sort (min-heap of size N) at query time is usually better.

5. **Floating point considerations**: P&L deltas accumulate floating point error. A strong candidate may mention using `BigDecimal` for production or periodic recomputation to correct drift.

## Red Flags in Candidate Solutions

- Recomputing all P&L from scratch on every tick
- No reverse index from instrument to positions (linear scan to find affected positions)
- Using a single flat map with composite keys (loses grouping efficiency)
- Ignoring that `getTopDesks` doesn't need a permanently sorted structure
- Not considering the fan-out cost of ticks across multiple desks
