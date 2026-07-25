Problem: Design a Real-Time VWAP Engine

Design a system that computes the Volume-Weighted Average Price (VWAP) for multiple instruments over a configurable sliding time window. 
The engine receives a continuous stream of executed trades and must answer VWAP queries at any point in time.

Core Requirements

Each trade has:
- symbol (String)
- price (double)
- quantity (int)
- timestamp (long) — epoch milliseconds

VWAP formula:
- VWAP = sum(price_i * quantity_i) / sum(quantity_i) over all trades in the window

Window behaviour:
- The window size is configurable per symbol at construction time (e.g. 5 minutes, 1 hour)
- Only trades within [now - windowSize, now] are included
- Stale trades must be evicted efficiently as time advances

Additional Notes
- Trade volume is highly variable — some symbols receive thousands of trades per second, others a handful per minute.
- Queries for VWAP may arrive at any time and must reflect the current window.
- If no trades exist in the current window for a symbol, VWAP should return NaN.
- You may assume timestamps are monotonically non-decreasing within a symbol.
- Discuss how your design handles a burst of trades followed by a quiet period.

Current Implementation:

class VWAPEngine {

    // Register a symbol with its window duration in milliseconds
    public void addSymbol(String symbol, long windowMs);

    // Ingest a new trade
    public void onTrade(String symbol, double price, int quantity, long timestamp);

    // Return the current VWAP for the symbol at the given query time
    public double getVWAP(String symbol, long queryTime);

    // Return the total volume in the current window
    public int getWindowVolume(String symbol, long queryTime);
}
