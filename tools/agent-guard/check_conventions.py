#!/usr/bin/env python3
# SPDX-License-Identifier: LGPL-2.1-or-later
# SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
"""Mechanically enforce agent-facing conventions that used to live only in AGENTS.md.

Runs without the Android SDK. Exit 0 on success, 1 on violations.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

SPDX_LICENSE = "SPDX-License-Identifier: LGPL-2.1-or-later"
SPDX_COPYRIGHT = "SPDX-FileCopyrightText:"

# android.util.Log is allowed only in the Timber bootstrap / feedback wrappers.
LOG_ALLOWLIST = {
    "app/src/main/java/org/fcitx/fcitx5/android/utils/Timber.kt",
    "app/src/main/java/org/fcitx/fcitx5/android/data/InputFeedbacks.kt",
}

PACKAGE_PREFIX = "org.fcitx.fcitx5.android"
APP_JAVA = ROOT / "app/src/main/java"
APP_TEST_JAVA = ROOT / "app/src/test/java"
NATIVE_LIB = ROOT / "app/src/main/cpp/native-lib.cpp"
CANDIDATE_UI = (
    ROOT
    / "app/src/main/java/org/fcitx/fcitx5/android/input/bar/ui/CandidateUi.kt"
)
IME_SERVICE = (
    ROOT
    / "app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt"
)
GRADLE_PROPS = ROOT / "gradle.properties"
CHANGELOG_DOCS = ROOT / "docs/更新内容.txt"
CHANGELOG_RAW = ROOT / "app/src/main/res/raw/changelog.txt"

SLOT_EXPECT = {
    "BlackBerryLeftSlot": 0,
    "BlackBerryInnerLeftSlot": 1,
    "BlackBerryCenterSlot": 2,
    "BlackBerryInnerRightSlot": 3,
    "BlackBerryRightSlot": 4,
    "BlackBerryBottomRowKeyCount": 5,
}

SOURCE_EXTS = {".kt", ".java", ".cpp", ".h", ".hpp", ".c"}


def rel(path: Path) -> str:
    return str(path.relative_to(ROOT)).replace("\\", "/")


def iter_sources(roots: list[Path]) -> list[Path]:
    out: list[Path] = []
    for root in roots:
        if not root.exists():
            continue
        for p in root.rglob("*"):
            if p.is_file() and p.suffix in SOURCE_EXTS:
                out.append(p)
    return out


def check_spdx(errors: list[str]) -> None:
    roots = [
        APP_JAVA,
        APP_TEST_JAVA,
        ROOT / "app/src/main/cpp",
    ]
    for path in iter_sources(roots):
        head = path.read_text(encoding="utf-8", errors="replace")[:1200]
        if SPDX_LICENSE not in head:
            errors.append(f"missing {SPDX_LICENSE}: {rel(path)}")
        if SPDX_COPYRIGHT not in head:
            errors.append(f"missing {SPDX_COPYRIGHT}: {rel(path)}")


def check_no_android_log(errors: list[str]) -> None:
    pattern = re.compile(r"\bandroid\.util\.Log\b|\bLog\.(v|d|i|w|e|wtf)\s*\(")
    for path in APP_JAVA.rglob("*.kt"):
        text = path.read_text(encoding="utf-8", errors="replace")
        if "android.util.Log" not in text and not re.search(
            r"(?<![A-Za-z])Log\.(v|d|i|w|e|wtf)\s*\(", text
        ):
            continue
        r = rel(path)
        if r in LOG_ALLOWLIST:
            continue
        # Timber.kt re-exports; InputFeedbacks may touch Log — allowlist only.
        if "import android.util.Log" in text or "android.util.Log" in text:
            errors.append(f"android.util.Log not allowed (use Timber): {r}")


def check_package_prefix(errors: list[str]) -> None:
    pkg_re = re.compile(r"^package\s+([A-Za-z0-9_.]+)\s*$", re.M)
    for root, base in (
        (APP_JAVA, ROOT / "app/src/main/java"),
        (APP_TEST_JAVA, ROOT / "app/src/test/java"),
    ):
        if not root.exists():
            continue
        for path in root.rglob("*.kt"):
            text = path.read_text(encoding="utf-8", errors="replace")
            m = pkg_re.search(text)
            if not m:
                errors.append(f"missing package declaration: {rel(path)}")
                continue
            pkg = m.group(1)
            if not pkg.startswith(PACKAGE_PREFIX):
                errors.append(
                    f"package must start with {PACKAGE_PREFIX}: {rel(path)} has {pkg}"
                )
                continue
            rel_dir = path.parent.relative_to(base)
            expected = ".".join(rel_dir.parts)
            if pkg != expected:
                errors.append(
                    f"package/dir mismatch: {rel(path)} package={pkg} expected={expected}"
                )


def check_kotlin_style_prop(errors: list[str]) -> None:
    text = GRADLE_PROPS.read_text(encoding="utf-8")
    if "kotlin.code.style=official" not in text:
        errors.append("gradle.properties must set kotlin.code.style=official")


def check_jni_prefix(errors: list[str]) -> None:
    if not NATIVE_LIB.exists():
        errors.append(f"missing {rel(NATIVE_LIB)}")
        return
    text = NATIVE_LIB.read_text(encoding="utf-8", errors="replace")
    # All JNI exports must stay under the app's mangled package prefix.
    allowed = "Java_org_fcitx_fcitx5_android_"
    unexpected = sorted(
        {
            m.group(0)
            for m in re.finditer(r"\bJava_[A-Za-z0-9_]+", text)
            if not m.group(0).startswith(allowed)
        }
    )
    for name in unexpected:
        errors.append(f"unexpected JNI symbol prefix: {name}")


def check_q25_slots(errors: list[str]) -> None:
    text = CANDIDATE_UI.read_text(encoding="utf-8")
    for name, value in SLOT_EXPECT.items():
        pat = rf"const val {name}\s*=\s*{value}\b"
        if not re.search(pat, text):
            errors.append(f"Q25 slot invariant broken: expected {name}={value}")


def check_q25_ime_overrides(errors: list[str]) -> None:
    text = IME_SERVICE.read_text(encoding="utf-8")
    if not re.search(
        r"override fun onEvaluateInputViewShown\s*\(\s*\)\s*=\s*true", text
    ):
        errors.append(
            "Q25 invariant: onEvaluateInputViewShown() must return true "
            "(hardware floating candidates)"
        )
    if not re.search(
        r"override fun onEvaluateFullscreenMode\s*\(\s*\)\s*=\s*false", text
    ):
        errors.append(
            "Q25 invariant: onEvaluateFullscreenMode() must return false "
            "(square 1:1 screen)"
        )


def check_changelog_sync(errors: list[str]) -> None:
    if not CHANGELOG_DOCS.exists() or not CHANGELOG_RAW.exists():
        errors.append("changelog files missing")
        return
    a = CHANGELOG_DOCS.read_text(encoding="utf-8")
    b = CHANGELOG_RAW.read_text(encoding="utf-8")
    if a != b:
        errors.append(
            "docs/更新内容.txt and app/src/main/res/raw/changelog.txt must be identical"
        )


CHECKS = [
    ("spdx", check_spdx),
    ("no_android_log", check_no_android_log),
    ("package_prefix", check_package_prefix),
    ("kotlin_style_prop", check_kotlin_style_prop),
    ("jni_prefix", check_jni_prefix),
    ("q25_slots", check_q25_slots),
    ("q25_ime_overrides", check_q25_ime_overrides),
    ("changelog_sync", check_changelog_sync),
]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--only",
        nargs="*",
        choices=[name for name, _ in CHECKS],
        help="Run a subset of checks",
    )
    args = parser.parse_args(argv)
    selected = set(args.only) if args.only else {name for name, _ in CHECKS}
    errors: list[str] = []
    for name, fn in CHECKS:
        if name in selected:
            fn(errors)
    if errors:
        print(f"agent-guard: {len(errors)} violation(s)", file=sys.stderr)
        for e in errors:
            print(f"  - {e}", file=sys.stderr)
        return 1
    print(f"agent-guard: ok ({len(selected)} checks)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
