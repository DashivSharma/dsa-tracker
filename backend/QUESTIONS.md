# The question list

312 problems, one per non-Sunday day, over a 365-day plan (52 Sundays plus one spare day are revision days, 53 in total).

**Source:** the topic order of the Lessgo "The 365" sheet (https://golessgo.in/problems/sheets/365). Of its 365 problems, 53 were dropped (listed below) to leave 312.

**Order:** topics follow the sheet. Inside each topic, problems go Easy, then Medium, then Hard. Ties keep the sheet's order. That gives a gradual ramp back into DSA: arrays and hashing first, dynamic programming near the end.

**Links:** the `url` column in `src/main/resources/questions.csv` is where each problem opens.
- Free LeetCode problems link to LeetCode.
- CSES problems (23) link to cses.fi, which is free.
- A LeetCode Premium problem should link to its GeeksforGeeks Practice page, or another free site, by editing its `url`. None of the 312 are known to be Premium, but this was not checked against LeetCode. Run `scripts/verify_slugs.py` and fix any row it flags.

## Dropped problems

### Repeats another problem on the sheet
- Longest Same-Colour Wall Segment with k Repaints (Medium, Sliding window: Sliding window)
- Password Strength (Sum of Distinct Chars over Substrings) (Medium, Prefix sums & difference arrays: Contribution technique)
- Command Autocomplete from History (Medium, Tries: Trie (prefix tree))
- Paths Avoiding Breach Radius (Medium, Graphs: Multi-source BFS)
- Existence of a Path with Edge Limit (Medium, Graphs: Union-find (disjoint set))
- Max Value within Budget (0/1 Knapsack) (Medium, Dynamic programming: 0/1 knapsack)
- Maximum Order Volume (Weighted Interval Scheduling) (Hard, Dynamic programming: State machine DP (stocks and jobs))
- In-Memory Database (CodeSignal ICF, 4 levels) (Medium, Design: Data structure design)

### Advanced niche topic
- Kth Ancestor of a Tree Node (Hard, Trees: Binary lifting and LCA)
- Company Queries II (Medium, Trees: Binary lifting and LCA)
- Distance Queries (Medium, Trees: Binary lifting and LCA)
- Critical Connections in a Network (Hard, Graphs: Strongly connected components)
- Flight Routes Check (Medium, Graphs: Strongly connected components)
- Reconstruct Itinerary (Hard, Graphs: Strongly connected components)
- Partition to K Equal Sum Subsets (Medium, Dynamic programming: Bitmask DP)
- Shortest Path Visiting All Nodes (Hard, Dynamic programming: Bitmask DP)
- Hamiltonian Flights (Hard, Dynamic programming: Bitmask DP)
- Elevator Rides (Medium, Dynamic programming: Bitmask DP)
- Number of Digit One (Hard, Dynamic programming: Digit DP)
- Numbers With Repeated Digits (Hard, Dynamic programming: Digit DP)
- Counting Numbers (Medium, Dynamic programming: Digit DP)
- Range Sum Query - Mutable (Medium, Range queries: Segment tree and Fenwick tree)
- Dynamic Range Minimum Queries (Medium, Range queries: Segment tree and Fenwick tree)
- Static Range Minimum Queries (Medium, Range queries: Segment tree and Fenwick tree)
- Range Update Queries (Medium, Range queries: Segment tree and Fenwick tree)
- Hotel Queries (Medium, Range queries: Segment tree and Fenwick tree)
- Count of Smaller Numbers After Self (Hard, Range queries: Segment tree and Fenwick tree)
- Reverse Pairs (Hard, Range queries: Segment tree and Fenwick tree)
- Inversions of Length 3 (Medium, Range queries: Segment tree and Fenwick tree)
- The Skyline Problem (Hard, Range queries: Segment tree and Fenwick tree)

### Very hard, and the pattern is already covered
- Count Removable Subarrays Leaving a Sorted Array (Hard, Two pointers: Two pointers)
- Subarrays with K Different Integers (Hard, Sliding window: Sliding window)
- Count Subarrays With Fixed Bounds (Hard, Sliding window: Sliding window)
- Shortest Subarray with Sum at Least K (Hard, Sliding window: Monotonic deque)
- Number of Submatrices That Sum to Target (Hard, Prefix sums & difference arrays: 2D prefix sums)
- Total Appeal of A String (Hard, Prefix sums & difference arrays: Contribution technique)
- Find K-th Smallest Pair Distance (Hard, Binary search: Binary search on the answer)
- Shortest Palindrome (Hard, Strings: String matching (KMP, Z, Rabin-Karp))
- Sudoku Solver (Hard, Recursion & backtracking: Backtracking)
- Word Break II (Hard, Recursion & backtracking: Backtracking)
- IPO (Hard, Heaps & priority queues: Top-K elements)
- Sliding Window Median (Hard, Heaps & priority queues: Two heaps)
- Smallest Range Covering Elements from K Lists (Hard, Heaps & priority queues: K-way merge)
- Minimum Number of Taps to Open to Water a Garden (Hard, Intervals & greedy: Greedy)
- Sum of Distances in Tree (Hard, Trees: DP on trees)
- Longest Path with Different Adjacent Characters (Hard, Trees: DP on trees)
- Checking Existence of Edge Length Limited Paths (Hard, Graphs: Union-find (disjoint set))
- Minimum Obstacle Removal to Reach Corner (Hard, Graphs: Dijkstra (weighted shortest path))
- Cherry Pickup II (Hard, Dynamic programming: Grid and matrix DP)
- Shortest Common Supersequence (Hard, Dynamic programming: Two-sequence DP (LCS))
- Palindrome Partitioning II (Hard, Dynamic programming: Palindrome DP)
- Strange Printer (Hard, Dynamic programming: Interval DP)
- Minimum Difficulty of a Job Schedule (Hard, Dynamic programming: State machine DP (stocks and jobs))


## Regenerating the list

`scripts/questions/sheet365.txt` holds all 365 sheet rows (`Title|E|M|H|slug`, grouped by topic and pattern) and `scripts/questions/generate_questions.py` applies the drop and sort rules. From `backend/`:

```bash
python3 -I scripts/questions/generate_questions.py scripts/questions/sheet365.txt src/main/resources/questions.csv /tmp/dropped.md
```

To swap a Premium problem for a free one, edit its `url` in `questions.csv` directly. Re-running the script overwrites those edits.
