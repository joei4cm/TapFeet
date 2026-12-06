#!/usr/bin/env python3
# SPDX-License-Identifier: LGPL-2.1-or-later
# SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
"""Self-tests for agent-guard (no Android SDK)."""

from __future__ import annotations

import unittest
from pathlib import Path

import check_conventions as guard

ROOT = Path(__file__).resolve().parents[2]


class CheckConventionsTest(unittest.TestCase):
    def test_q25_slot_invariants_hold_on_tree(self) -> None:
        errors: list[str] = []
        guard.check_q25_slots(errors)
        self.assertEqual(errors, [])

    def test_q25_ime_overrides_hold_on_tree(self) -> None:
        errors: list[str] = []
        guard.check_q25_ime_overrides(errors)
        self.assertEqual(errors, [])

    def test_kotlin_style_prop_present(self) -> None:
        errors: list[str] = []
        guard.check_kotlin_style_prop(errors)
        self.assertEqual(errors, [])

    def test_changelog_files_identical(self) -> None:
        errors: list[str] = []
        guard.check_changelog_sync(errors)
        self.assertEqual(errors, [])

    def test_main_ok_for_mechanical_subset(self) -> None:
        rc = guard.main(
            [
                "--only",
                "q25_slots",
                "q25_ime_overrides",
                "kotlin_style_prop",
                "changelog_sync",
                "jni_prefix",
            ]
        )
        self.assertEqual(rc, 0)

    def test_slot_expect_covers_five_blackberry_keys(self) -> None:
        self.assertEqual(guard.SLOT_EXPECT["BlackBerryLeftSlot"], 0)
        self.assertEqual(guard.SLOT_EXPECT["BlackBerryRightSlot"], 4)
        self.assertEqual(guard.SLOT_EXPECT["BlackBerryBottomRowKeyCount"], 5)


if __name__ == "__main__":
    unittest.main()
