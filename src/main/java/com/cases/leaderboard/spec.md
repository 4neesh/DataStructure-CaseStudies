Problem: Design a Real-Time P&L Leaderboard

Design a position tracking and profit-and-loss system for a multi-trader trading desk.
The system records trade executions, tracks live market prices, computes unrealized P&L
per trader, and supports ranked leaderboard queries across all traders.

Core Requirements

Each fill (trade execution) contains:
- fillId (long) — globally unique, monotonically increasing
- traderId (String)
- instrument (String)
- side (BUY or SELL)
- quantity (int)
- price (double) — execution price

Position and P&L rules:
- Net position = total bought quantity - total sold quantity for a (trader, instrument) pair
- Unrealized P&L per instrument = netPosition * (currentMarketPrice - averageCostBasis)
- Total P&L for a trader = sum of unrealized P&L across all held instruments
- Average cost basis blends when adding to a position in the same direction
- When a position flips direction (long to short or vice versa), the cost basis resets
  to the fill price for the excess quantity

Market data:
- Market price updates arrive per instrument, extremely frequently (thousands/sec/instrument)
- Multiple traders may hold positions in the same instrument
- Price updates must be reflected in P&L and leaderboard rankings

Additional Notes
- Fill busts (reversals) are rare but must correctly unwind the position and P&L
- getTopTraders returns traders ordered by total P&L descending
- If a trader has no open positions, their P&L is 0
- All operations should aim to be efficient (discuss time complexity in interview)
- Discuss the tension between frequent market price writes and leaderboard read performance

Current Implementation:

```java
enum Side {
    BUY,
    SELL
}

class PnLLeaderboard {

    // Record a new trade execution
    public void recordFill(long fillId, String traderId, String instrument,
                           Side side, int quantity, double price);

    // Update the live market price for an instrument
    public void updateMarketPrice(String instrument, double price);

    // Get current total unrealized P&L for a trader
    public double getPnL(String traderId);

    // Get net position for a trader in a specific instrument
    public int getPosition(String traderId, String instrument);

    // Get top K traders by total P&L, descending
    public List<String> getTopTraders(int k);

    // Reverse a previously recorded fill — must correctly unwind position and P&L
    public void bustFill(long fillId); 
}
```
