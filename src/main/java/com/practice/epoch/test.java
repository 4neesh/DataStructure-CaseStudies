package com.practice.epoch;
/**
public class Solution {

// on_add(order_id: int, side: Side, qty: int, price: float, priority: int)
// on_change(order_id: int, side: Side, qty: int, price: float, priority: int)
// on_delete(order_id: int)



 Bid
 0: 10 @ 10.0 (5 @ 10.0) (4 @ 10.0) (1 @ 10.0)
 1: 5 @ 9.00 (3 @ 9.0) (2 @ 9.0)

 Ask/Offer
 0: 7 @ 11.0 (2 @ 11.0) (5 @ 11.0)

 **/


    /**

     How do we maintain ordered price levels on each side?
     For buy and sell (two separate linkedlists)
     LinkedList<Double> -> store our prices levels. allow to add, remove and change.
     cant have a queue/deque for maintaining order because price levels come at unordered times

     Map<Double (price), OrderStore (custom class)>

     OrderStore class
     -
     - price
     - qty
     - list<orders> -> orderid


    public int getPriceLevelQty(Side side, int index) {

    }

    public double getPriceLevelPrice(Side side, int index) {

    }



    public void onAdd(int orderId, Side side, int qty, double price, int priority) {

        //if side..
        //!does map containsKey(price)
        //use a listiterator on linkedlist and place it in there 0(n)

        //update map
        //OrderStore os = computeIfabsent -> price
        //set if null (price);
        //cumulate the quantity based on our order

    }

    public void onChange(int orderId, Side side, int qty, double price, int priority)
    {
        // Side cannot change   
    }

    public void onDelete(int orderId){

    }

}
*/

// """
// Design an order-by-order order book data structure with the following behavior and interface.




// Goal
// -----
// Maintain all resting orders per side (Buy/Sell), grouped by price level, with an explicit per-order
// priority. Support a price-level “view” API commonly used by trading systems.

// Key definitions & rules
// -----------------------
// - Side: { Buy, Sell }.
// - Priority (int): lower value = higher priority.
//   If two orders have the same priority, break ties by FIFO arrival sequence.
// - Price level: all orders resting at the same price on a given side.
// - Level index: level = 0 is the best price (max price for bids, min price for asks).
//   Levels are compact (no gaps for empty levels).
// - Quantities are positive integers.
// - Prices are floats
// - `on_change` may modify any subset of fields (qty, price, priority).

// Required price-level view
// -------------------------
// - get_bid_price(level: int) -> float
// - get_ask_price(level: int) -> float
// - get_bid_qty(level: int) -> int     # sum of quantities at that bid level
// - get_ask_qty(level: int) -> int     # sum of quantities at that ask level


// Update events to implement
// --------------------------
// enum Side:
//     Buy, Sell

// on_add(order_id: int, side: Side, qty: int, price: float, priority: int)
// on_change(order_id: int, side: Side, qty: int, price: float, priority: int)
// on_delete(order_id: int)

// """

// from __future__ import annotations
// from enum import Enum
// from dataclasses import dataclass
// from typing import Iterable, List, Optional


// class Side(Enum):
//     Buy = "Buy"
//     Sell = "Sell"


// @dataclass(frozen=True)
// class Order:
//     order_id: int
//     side: Side
//     qty: int
//     price: float
//     priority: int


// class OrderBook:
//     # === Price-level view API (implement) ===
//     def get_bid_price(self, level: int) -> float:
//         """Return the price at the 0-based bid level (best bid is level 0)."""
//         raise NotImplementedError  # TODO

//     def get_ask_price(self, level: int) -> float:
//         """Return the price at the 0-based ask level (best ask is level 0)."""
//         raise NotImplementedError  # TODO

//     def get_bid_qty(self, level: int) -> int:
//         """Return the aggregate quantity at the bid price level."""
//         raise NotImplementedError  # TODO

//     def get_ask_qty(self, level: int) -> int:
//         """Return the aggregate quantity at the ask price level."""
//         raise NotImplementedError  # TODO


//     # === Update events (implement) ===
//     def on_add(self, order_id: int, side: Side, qty: int, price: float, priority: int) -> None:
//         """
//         Add a new resting order. Lower 'priority' value = higher priority.
//         Break ties within the same priority by FIFO arrival sequence.
//         """
//         raise NotImplementedError  # TODO

//     def on_change(self, order_id: int, side: Side, qty: int, price: float, priority: int) -> None:
//         """
//         Modify qty/price/priority.
//         """
//         raise NotImplementedError  # TODO

//     def on_delete(self, order_id: int) -> None:
//         """Remove the order and drop the price level if it becomes empty."""
//         raise NotImplementedError  # TODO