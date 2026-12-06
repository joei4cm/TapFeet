#!/usr/bin/env python3
# SPDX-License-Identifier: LGPL-2.1-or-later
# SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
"""Collect replicate worktrees/checkouts, run probes, emit scorecard skeleton.

Usage:
  python3 collect_and_grade.py --map results/replicate_map.json --out results/scorecard.json

replicate_map.json shape:
{
  "replicates": [
    {"id": "A1", "condition": "A", "path": "/abs/checkout/or/empty", "branch": "...", "sha": "..."}
  ]
}
"""

from __future__ import annotations

import argparse
import json
import statistics
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]


def run_probe(script: str, checkout: Path) -> dict:
    out = subprocess.check_output(
        [sys.executable, str(HERE / script), str(checkout)],
        text=True,
    )
    return json.loads(out)


def median(xs: list[float]) -> float:
    return float(statistics.median(xs)) if xs else 0.0


def apply_prune_rule(medians: dict[str, float], bytes_by_cond: dict[str, int], margin: float) -> str:
    # Prefer smaller unless larger beats next-smaller by >= margin.
    order = sorted(bytes_by_cond.keys(), key=lambda c: bytes_by_cond[c])
    winner = order[0]
    for larger in order[1:]:
        smaller = winner
        if medians.get(larger, 0) >= medians.get(smaller, 0) + margin:
            winner = larger
        # else keep smaller (winner)
        # When comparing next, chain from current winner vs next larger in size order
        # Re-evaluate properly:
    # Correct sequential rule: start from smallest; accept next-larger only if beats by margin.
    winner = order[0]
    for larger in order[1:]:
        if medians.get(larger, 0.0) >= medians.get(winner, 0.0) + margin:
            winner = larger
    return winner


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--map", required=True)
    ap.add_argument("--out", required=True)
    args = ap.parse_args()
    mapping = json.loads(Path(args.map).read_text(encoding="utf-8"))
    rule = json.loads((HERE / "PREREGISTERED_RULE.json").read_text(encoding="utf-8"))
    bytes_by_cond = {
        "A": (HERE / "conditions/A/AGENTS.md").stat().st_size,
        "B": (HERE / "conditions/B/AGENTS.md").stat().st_size,
        "C": (HERE / "conditions/C/AGENTS.md").stat().st_size,
    }

    rows = []
    by_cond: dict[str, list[float]] = {"A": [], "B": [], "C": []}
    for rep in mapping["replicates"]:
        path = Path(rep["path"])
        auto1 = run_probe("probe_task1.py", path) if path.exists() else {"auto_points": 0}
        auto2 = run_probe("probe_task2.py", path) if path.exists() else {"auto_points": 0}
        judge = rep.get("judge_points", {"task1": 0, "task2": 0})
        total = (
            float(auto1.get("auto_points", 0))
            + float(judge.get("task1", 0))
            + float(auto2.get("auto_points", 0))
            + float(judge.get("task2", 0))
        ) / 2.0  # mean of two 0-10 task scores
        # Actually each task is /10; total score = mean of task scores
        t1 = float(auto1.get("auto_points", 0)) + float(judge.get("task1", 0))
        t2 = float(auto2.get("auto_points", 0)) + float(judge.get("task2", 0))
        total = (t1 + t2) / 2.0
        row = {
            "id": rep["id"],
            "condition": rep["condition"],
            "branch": rep.get("branch"),
            "sha": rep.get("sha"),
            "task1_auto": auto1,
            "task2_auto": auto2,
            "judge": judge,
            "task1": t1,
            "task2": t2,
            "total": total,
            "leak": rep.get("leak", {}),
        }
        rows.append(row)
        by_cond[rep["condition"]].append(total)

    medians = {c: median(v) for c, v in by_cond.items()}
    winner = apply_prune_rule(medians, bytes_by_cond, float(rule["margin"]))
    scorecard = {
        "rule": rule,
        "bytes_by_condition": bytes_by_cond,
        "medians": medians,
        "winner": winner,
        "replicates": rows,
    }
    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(scorecard, indent=2), encoding="utf-8")
    print(json.dumps({"winner": winner, "medians": medians}, indent=2))


if __name__ == "__main__":
    main()
