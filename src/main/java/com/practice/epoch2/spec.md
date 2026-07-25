Problem: Design an Order Book

Design a data structure to represent an order-by-order order book for a trading system.

The system must maintain buy (bid) and sell (ask) orders, grouped into price levels, and support efficient updates and queries.

Core Requirements
Each order has:
- orderId (int)
- side (BUY or SELL)
- quantity (int)
- price (double)
- priority (int)

Priority rules:
- Lower priority value = higher priority
- If equal priority → use FIFO (arrival order)

Price levels:
- Orders are grouped by price
- Each level aggregates total quantity
- Levels must be sorted:
- Bids: highest price first
- Asks: lowest price first

Level indexing:
- Level 0 = best price
- Levels are contiguous (no gaps)

Additional Notes
- When an order is deleted or moved, update the corresponding price level.
- If a price level becomes empty, it should be removed.
- All operations should aim to be efficient (discuss time complexity in interview).
- You may assume orderId is unique.

Current Implementation:

enum Side {
BUY,
SELL
}

class OrderBook {

    // === Price level queries ===

    // Returns price at given bid level (0 = best bid)
    public double getBidPrice(int level);

    // Returns price at given ask level (0 = best ask)
    public double getAskPrice(int level);

    // Returns total quantity at given bid level
    public int getBidQuantity(int level);

    // Returns total quantity at given ask level
    public int getAskQuantity(int level);


    // === Order updates ===

    // Add a new order
    public void onAdd(int orderId, Side side, int quantity, double price, int priority);

    // Modify an existing order (qty, price, priority may change)
    public void onChange(int orderId, Side side, int quantity, double price, int priority);

    // Delete an order
    public void onDelete(int orderId);
}
