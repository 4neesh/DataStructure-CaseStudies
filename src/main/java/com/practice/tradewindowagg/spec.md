🧠 Question 1 — Real-Time Trade Window Aggregator
Context

You are building a component for a trading system that receives a continuous stream of trades for multiple instruments.

The system must maintain a rolling time window of recent trades and expose real-time metrics used by trading UIs and risk systems.

Requirements
Incoming data
Trades arrive one-by-one, in real time
Each trade contains:
instrument identifier
timestamp (monotonic, but not guaranteed strictly ordered)
price
quantity
Core functionality

You must support the following operations:

1. Ingest trades
   Add a new trade into the system
   Must be efficient (high throughput)
2. Rolling time window
   Only trades within the last X seconds (e.g. 60 seconds) should be considered “active”
   Older trades must be removed automatically or lazily
   The window is per instrument
3. Aggregated metrics (per instrument)

At any time, you must support:

Total traded volume in the window
Volume-weighted average price (VWAP)
Latest traded price
4. Recent trade access
   Ability to retrieve the last N trades for an instrument (ordered correctly)
5. Performance constraints
   Trade ingestion must be fast (near O(1) or amortized)
   Queries should be fast (ideally O(1) or O(log n))
   System should handle high-frequency data
6. Edge cases
   Trades may arrive slightly out of order
   Multiple instruments are processed independently
   Window eviction must not break aggregate correctness