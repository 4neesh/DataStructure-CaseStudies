🧠 Question 3 — Real-Time Top-K Trending Items
Context

You are building a component for a platform (e.g. trading dashboard, social feed, analytics system) that tracks trending items in real time.

Events stream in continuously, and each event references an itemId.

Requirements
Incoming data
Each event contains:
itemId
timestamp
Events arrive in real time
Events may be slightly out of order
Core functionality
1. Ingest events
   Increment the count for the given itemId
   Must support high throughput
2. Sliding window
   Only consider events in the last T seconds
   Window must be strict
3. Top-K query

Support:

getTopK(k) → returns k items with highest counts
Must be fast
Ordering must be correct (highest first)
4. Updates
   Counts change continuously as:
   new events arrive
   old events expire
   Constraints
   Large number of distinct itemIds
   High event rate
   Memory must be bounded
   Query should not require full recomputation
   Edge cases
   Multiple items with same count
   Items dropping out of window
   Items re-entering later
   Out-of-order events