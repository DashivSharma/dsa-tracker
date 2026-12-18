import csv, sys, collections
SRC, OUT_CSV, OUT_DROP = sys.argv[1:4]
D = {"E": "Easy", "M": "Medium", "H": "Hard"}
rows, phase, group = [], None, None
for line in open(SRC):
    line = line.rstrip("\n")
    if line.startswith("## "): group = line[3:]; continue
    if line.startswith("# "): phase = line[2:]; continue
    p = line.split("|")
    title, d, slug = p[0], D[p[1]], p[2]
    rows.append(dict(title=title, difficulty=d, slug=slug, oa=len(p) > 3, topic=group, phase=phase, idx=len(rows)))
assert len(rows) == 365, len(rows)

drop = {}  # idx -> reason
# A: company-assessment rows that repeat a problem already on the list
by_slug = collections.defaultdict(list)
for r in rows: by_slug[r["slug"]].append(r)
for slug, rs in by_slug.items():
    if len(rs) > 1:
        for r in rs:
            if r["oa"]: drop[r["idx"]] = "Repeats another problem on the sheet"
# B: advanced niche groups
ADV = {"Segment tree and Fenwick tree", "Digit DP", "Binary lifting and LCA", "Strongly connected components", "Bitmask DP"}
for r in rows:
    if r["topic"] in ADV and r["idx"] not in drop: drop[r["idx"]] = "Advanced niche topic"
# C: very hard problems in patterns the plan already covers
HARD = """Count Removable Subarrays Leaving a Sorted Array|Subarrays with K Different Integers|Count Subarrays With Fixed Bounds|Shortest Subarray with Sum at Least K|Number of Submatrices That Sum to Target|Total Appeal of A String|Find K-th Smallest Pair Distance|Shortest Palindrome|Sudoku Solver|Word Break II|IPO|Sliding Window Median|Smallest Range Covering Elements from K Lists|Minimum Number of Taps to Open to Water a Garden|Sum of Distances in Tree|Longest Path with Different Adjacent Characters|Minimum Obstacle Removal to Reach Corner|Checking Existence of Edge Length Limited Paths|Cherry Pickup II|Shortest Common Supersequence|Strange Printer|Minimum Difficulty of a Job Schedule|Palindrome Partitioning II""".split("|")
titles = {r["title"]: r for r in rows}
for t in HARD:
    r = titles[t]
    assert r["idx"] not in drop, f"already dropped: {t}"
    drop[r["idx"]] = "Very hard, and the pattern is already covered"
A = sum(1 for v in drop.values() if v.startswith("Repeats")); B = sum(1 for v in drop.values() if v.startswith("Advanced")); C = sum(1 for v in drop.values() if v.startswith("Very"))
print("dropped: repeats", A, "advanced", B, "very hard", C, "total", len(drop))
assert len(drop) == 53, len(drop)

kept = [r for r in rows if r["idx"] not in drop]
assert len(kept) == 312
# order: topics in sheet order; inside a topic Easy, Medium, Hard; sheet order breaks ties
phases = list(dict.fromkeys(r["phase"] for r in kept))
rank = {"Easy": 0, "Medium": 1, "Hard": 2}
ordered = []
for ph in phases:
    ordered += sorted([r for r in kept if r["phase"] == ph], key=lambda r: (rank[r["difficulty"]], r["idx"]))

def url(slug):
    return f"https://cses.fi/problemset/task/{slug[5:]}" if slug.startswith("cses:") else f"https://leetcode.com/problems/{slug}/"
seen_url = set()
with open(OUT_CSV, "w", newline="") as f:
    w = csv.writer(f, lineterminator="\n")
    w.writerow(["order", "title", "slug", "difficulty", "topic", "phase", "url"])
    for i, r in enumerate(ordered, 1):
        slug = r["slug"].replace(":", "-")
        u = url(r["slug"]); assert u not in seen_url, u; seen_url.add(u)
        w.writerow([i, r["title"], slug, r["difficulty"], r["topic"], r["phase"], u])
titles_seen = [r["title"] for r in ordered]; assert len(set(titles_seen)) == len(titles_seen), "duplicate titles"

with open(OUT_DROP, "w") as f:
    for reason in ["Repeats another problem on the sheet", "Advanced niche topic", "Very hard, and the pattern is already covered"]:
        f.write(f"### {reason}\n")
        for r in rows:
            if drop.get(r["idx"]) == reason: f.write(f"- {r['title']} ({r['difficulty']}, {r['phase']}: {r['topic']})\n")
        f.write("\n")
cnt = collections.Counter(r["phase"] for r in ordered)
print("phases:", [(p, cnt[p]) for p in phases])
print("difficulty:", collections.Counter(r["difficulty"] for r in ordered))
print("first 12:", [r["title"] for r in ordered[:12]])
print("sources: cses", sum(1 for r in ordered if r["slug"].startswith("cses:")), "oa", sum(1 for r in ordered if r["oa"]))
