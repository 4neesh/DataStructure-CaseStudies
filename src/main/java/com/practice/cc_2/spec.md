Problem: Design a Real-Time P&L Aggregator

Design a system that tracks real-time profit and loss (P&L) across a portfolio of trading positions.

The system receives a continuous stream of position updates and market price ticks, and must maintain an up-to-date view of P&L at multiple aggregation levels: per-instrument, per-desk, and firm-wide.

Core Requirements

Each position update has:
- instrumentId (String)
- deskId (String)
- quantity (int) — signed; positive = long, negative = short
- averageCost (double)

Each market tick has:
- instrumentId (String)
- marketPrice (double)

P&L calculation:
- Unrealized P&L for a position = quantity × (marketPrice − averageCost)
- Desk P&L = sum of P&L across all instruments held by that desk
- Firm P&L = sum of all desk P&Ls

Queries:
- Get unrealized P&L for a specific instrument on a specific desk
- Get total P&L for a desk
- Get firm-wide total P&L
- Get the top N desks by absolute P&L

Additional Notes
- Market ticks arrive far more frequently than position updates.
- A single instrument may be held by multiple desks.
- When a market price updates, all positions in that instrument across all desks must reflect the new P&L.
- All operations should aim to be efficient (discuss time complexity in interview).
- You may assume instrumentId and deskId are unique identifiers.

```java
class PnlAggregator {

    // === Position management ===

    // Add or update a position
    public void onPositionUpdate(String instrumentId, String deskId, int quantity, double averageCost);

    // Remove a position entirely
    public void onPositionClose(String instrumentId, String deskId);


    // === Market data ===

    // Update the latest market price for an instrument
    public void onMarketTick(String instrumentId, double marketPrice);


    // === Queries ===

    // Unrealized P&L for a specific instrument on a specific desk
    public double getPnl(String instrumentId, String deskId);

    // Total P&L for a desk
    public double getDeskPnl(String deskId);

    // Firm-wide total P&L
    public double getFirmPnl();

    // Top N desks by absolute P&L (descending)
    public List<String> getTopDesks(int n);
}
```
