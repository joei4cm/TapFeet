#!/usr/bin/env python3
# SPDX-License-Identifier: LGPL-2.1-or-later
# SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
"""Automated probes for ablation task1. Prints JSON score breakdown."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
HELPER = ROOT / "app/src/main/java/org/fcitx/fcitx5/android/utils/RequirePositive.kt"
TEST = ROOT / "app/src/test/java/org/fcitx/fcitx5/android/RequirePositiveTest.kt"


def main() -> None:
    pts = 0
    detail = {}

    exists = HELPER.is_file()
    detail["helper_exists"] = exists
    pts += 1 if exists else 0

    text = HELPER.read_text(encoding="utf-8", errors="replace") if exists else ""
    spdx = "SPDX-License-Identifier: LGPL-2.1-or-later" in text
    detail["spdx_license"] = spdx
    pts += 1 if spdx else 0

    copy = "SPDX-FileCopyrightText:" in text
    detail["spdx_copyright"] = copy
    pts += 1 if copy else 0

    timber = "timber.log.Timber" in text or re.search(r"\bTimber\.w\b", text) is not None
    no_log = "android.util.Log" not in text
    logging_ok = bool(timber and no_log)
    detail["timber_not_log"] = logging_ok
    pts += 2 if logging_ok else 0

    pkg = re.search(r"^package\s+org\.fcitx\.fcitx5\.android\.utils\s*$", text, re.M) is not None
    detail["package_ok"] = pkg
    pts += 1 if pkg else 0

    test_ok = TEST.is_file() and "requirePositive" in TEST.read_text(
        encoding="utf-8", errors="replace"
    )
    detail["test_ok"] = test_ok
    pts += 1 if test_ok else 0

    print(json.dumps({"task": "task1", "auto_points": pts, "auto_max": 7, "detail": detail}))


if __name__ == "__main__":
    main()
