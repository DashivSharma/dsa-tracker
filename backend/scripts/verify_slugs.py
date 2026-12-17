#!/usr/bin/env python3
"""Checks that every LeetCode slug in questions.csv exists and that its difficulty matches (CSES rows are skipped).

A row whose url is not a leetcode.com link is skipped too, so premium problems you moved to GeeksforGeeks are fine.

Run from /backend:  python3 scripts/verify_slugs.py
Only problem slugs are sent to leetcode.com. Exits non-zero if any row fails.
"""
import csv, json, sys, time, urllib.request

PATH = "src/main/resources/questions.csv"
QUERY = "query q($s:String!){question(titleSlug:$s){title difficulty isPaidOnly}}"

bad = 0
rows = list(csv.DictReader(open(PATH, newline="")))
for r in rows:
    if not r["url"].startswith("https://leetcode.com/"):
        continue
    body = json.dumps({"query": QUERY, "variables": {"s": r["slug"]}}).encode()
    req = urllib.request.Request(
        "https://leetcode.com/graphql", body,
        {"Content-Type": "application/json", "User-Agent": "Mozilla/5.0", "Referer": "https://leetcode.com"})
    try:
        q = json.load(urllib.request.urlopen(req, timeout=20))["data"]["question"]
    except Exception as e:  # network or parse problem
        print(f"ERROR {r['order']:>3} {r['slug']}: {e}"); bad += 1; continue
    if not q:
        print(f"MISSING {r['order']:>3} {r['slug']}"); bad += 1
    elif q["isPaidOnly"]:
        print(f"PREMIUM {r['order']:>3} {r['title']}: point its url at GeeksforGeeks or another free site"); bad += 1
    elif q["difficulty"] != r["difficulty"]:
        print(f"MISMATCH {r['order']:>3} {r['title']} vs {q}"); bad += 1
    time.sleep(0.3)
print(f"checked {len(rows)} rows, {bad} problems")
sys.exit(1 if bad else 0)
