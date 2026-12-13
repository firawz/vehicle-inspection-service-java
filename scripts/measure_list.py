#!/usr/bin/env python3
"""Measure GET /api/v1/inspections latency: median and p95 over N runs after warm-up.

Standard library only, like seed_via_api.py. Example:
    python3 scripts/measure_list.py "status=SUBMITTED&limit=20&page=2000" "status=SUBMITTED&limit=20&cursor=<c>"
"""
import argparse
import math
import statistics
import time
import urllib.request


def timed_get(url):
    t0 = time.perf_counter()
    with urllib.request.urlopen(url, timeout=60) as r:
        r.read()
    return (time.perf_counter() - t0) * 1000


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--base-url", default="http://localhost:8080")
    ap.add_argument("--runs", type=int, default=30)
    ap.add_argument("--warmup", type=int, default=5)
    ap.add_argument("query", nargs="+", help="query string, e.g. status=SUBMITTED&limit=20&page=1")
    a = ap.parse_args()
    for q in a.query:
        url = a.base_url.rstrip("/") + "/api/v1/inspections?" + q
        for _ in range(a.warmup):
            timed_get(url)
        samples = sorted(timed_get(url) for _ in range(a.runs))
        p95 = samples[math.ceil(0.95 * len(samples)) - 1]
        print("%s median=%.1fms p95=%.1fms runs=%d" % (q, statistics.median(samples), p95, a.runs))


if __name__ == "__main__":
    main()
