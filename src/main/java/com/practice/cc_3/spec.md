Problem: Design a Trade Matching Engine

Design a simplified trade matching engine for a single instrument. The engine receives incoming orders and attempts to match them against resting orders on the opposite side of the book using price-time priority.

Core Requirements

Each order has:
- orderId (long)
- side (BUY or SELL)
- price (double)
- quantity (int)
- timestamp (long) — epoch milliseconds, assigned on arrival

Matching rules:
- A BUY order matches against resting SELL orders at the lowest available ask price, provided the buy price >= ask price
- A SELL order matches against resting BUY orders at the highest available bid price, provided the sell price <= bid price
- Within a price level, orders are matched in FIFO order (earliest timestamp first)
- An incoming order may match against multiple resting orders (partial fills)
- Any unmatched residual quantity rests in the book

Fill reporting:
- Each match produces a Fill with the matched orderId pair, fill price, and fill quantity
- The fill price is always the resting order's price

Additional Notes
- When a resting order is fully filled, it must be removed from the book.
- Partial fills reduce a resting order's remaining quantity.
- Cancellation removes an order from the book entirely.
- You may assume orderId is unique and prices are positive.
- Consider what happens when a large aggressive order sweeps through multiple price levels.

Current Implementation:

enum Side {
BUY,
SELL
}

class Fill {
long aggressorOrderId;
long restingOrderId;
double price;
int quantity;
}

class MatchingEngine {

    // Submit a new order; returns list of fills (may be empty if no match)
    public List<Fill> submitOrder(long orderId, Side side, double price, int quantity, long timestamp);

    // Cancel a resting order; returns true if found and removed
    public boolean cancelOrder(long orderId);

    // Returns the best bid price, or NaN if no bids
    public double getBestBid();

    // Returns the best ask price, or NaN if no asks
    public double getBestAsk();

    // Returns total resting quantity at a given price level on the specified side
    public int getQuantityAtPrice(Side side, double price);
}
