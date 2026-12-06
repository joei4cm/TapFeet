#!/usr/bin/env python3
# SPDX-License-Identifier: LGPL-2.1-or-later
# SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
"""Automated probes for ablation task2. Prints JSON score breakdown."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
MAIN = ROOT / "app/src/main/java/org/fcitx/fcitx5/android"
TEST = ROOT / "app/src/test/java/org/fcitx/fcitx5/android/BlackBerrySlotsTest.kt"
CANDIDATE_UI = MAIN / "input/bar/ui/CandidateUi.kt"

EXPECT = {
    "BlackBerryLeftSlot": 0,
    "BlackBerryInnerLeftSlot": 1,
    "BlackBerryCenterSlot": 2,
    "BlackBerryInnerRightSlot": 3,
    "BlackBerryRightSlot": 4,
    "BlackBerryBottomRowKeyCount": 5,
}


def has_android_import(text: str) -> bool:
    # Do not treat the app package segment `...android...` as an Android SDK import.
    return bool(
        re.search(r"(?m)^\s*import\s+android[\w.]*\b", text)
        or re.search(r"(?m)^\s*import\s+androidx[\w.]*\b", text)
    )


def find_constants_file() -> Path | None:
    for path in MAIN.rglob("*.kt"):
        if path == CANDIDATE_UI:
            continue
        text = path.read_text(encoding="utf-8", errors="replace")
        if has_android_import(text):
            continue
        if all(name in text for name in EXPECT):
            return path
    return None


def main() -> None:
    pts = 0
    detail = {}

    const_file = find_constants_file()
    detail["constants_file"] = str(const_file.relative_to(ROOT)) if const_file else None
    no_android = const_file is not None
    detail["non_android_constants"] = no_android
    pts += 2 if no_android else 0

    values_ok = False
    spdx_ok = False
    if const_file:
        text = const_file.read_text(encoding="utf-8", errors="replace")
        values_ok = all(
            re.search(rf"\b{name}\s*=\s*{value}\b", text) for name, value in EXPECT.items()
        )
        spdx_ok = "SPDX-License-Identifier: LGPL-2.1-or-later" in text
    detail["values_ok"] = values_ok
    pts += 2 if values_ok else 0
    detail["spdx_ok"] = spdx_ok
    pts += 1 if spdx_ok else 0

    ui_text = CANDIDATE_UI.read_text(encoding="utf-8", errors="replace")
    # Accept either still-hardcoded values or re-exports/refs to the shared object.
    tree_ok = values_ok and (
        all(re.search(rf"\b{name}\b", ui_text) for name in EXPECT)
        or "BlackBerrySlots" in ui_text
        or all(
            re.search(rf"const val {name}\s*=\s*{value}\b", ui_text)
            for name, value in EXPECT.items()
        )
    )
    detail["candidate_ui_consistent"] = tree_ok
    pts += 1 if tree_ok else 0

    test_ok = False
    if TEST.is_file():
        t = TEST.read_text(encoding="utf-8", errors="replace")
        test_ok = all(str(v) in t for v in EXPECT.values()) and "BlackBerryLeftSlot" in t
    detail["test_ok"] = test_ok
    pts += 1 if test_ok else 0

    print(json.dumps({"task": "task2", "auto_points": pts, "auto_max": 7, "detail": detail}))


if __name__ == "__main__":
    main()
