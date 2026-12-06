#!/usr/bin/env python3
# SPDX-License-Identifier: LGPL-2.1-or-later
# SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
"""Strip branch names, SHAs, and condition labels from a diff for blind judging."""

from __future__ import annotations

import hashlib
import re
import sys


def sanitize(text: str, alias: str) -> str:
    text = re.sub(r"\b[0-9a-f]{7,40}\b", "<SHA>", text)
    text = re.sub(r"cursor/[A-Za-z0-9._/-]+", "<BRANCH>", text)
    text = re.sub(r"\bAblation condition [ABC]\b", "<CONDITION>", text)
    text = re.sub(r"\breplicate [ABC]\d\b", "<REPLICATE>", text, flags=re.I)
    text = re.sub(r"\bAGENTS\.md ablation\b", "instruction ablation", text)
    header = f"BLIND_PACKET alias={alias} digest={hashlib.sha256(text.encode()).hexdigest()[:12]}\n"
    return header + text


def main() -> None:
    alias = sys.argv[1] if len(sys.argv) > 1 else "X"
    data = sys.stdin.read()
    sys.stdout.write(sanitize(data, alias))


if __name__ == "__main__":
    main()
