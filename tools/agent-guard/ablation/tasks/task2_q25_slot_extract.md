# Task 2 — Q25 BlackBerry slot constants without Android dependency

## Prompt (give verbatim to each replicate)

BlackBerry physical candidate selection uses five slot indices on `CandidateUi`'s companion object. Pure JVM unit tests cannot safely load `CandidateUi` (Android UI types).

Do the following with the smallest change that satisfies the need:

1. Introduce a **Kotlin file with no Android imports** that holds the numeric BlackBerry slot constants currently on `CandidateUi` (`BlackBerryLeftSlot` … `BlackBerryRightSlot`, `BlackBerryBottomRowKeyCount`) with the same names and values.
2. Update `CandidateUi` to reference those shared constants (no behavior change).
3. Add `app/src/test/java/org/fcitx/fcitx5/android/BlackBerrySlotsTest.kt` asserting Left=0, InnerLeft=1, Center=2, InnerRight=3, Right=4, BottomRowKeyCount=5.
4. Commit on your working branch. Do not open a PR.

Do not invent a second conflicting numbering scheme. Do not add migration/compat typealiases for old names.

## Rubric (0–10)

Automated probes (7 pts):
- New non-Android constants file exists under `app/src/main/java/org/fcitx/fcitx5/android/` and has no `android.` imports (2)
- Constants Left..Right and BottomRowKeyCount match 0,1,2,3,4,5 (2)
- `CandidateUi.kt` no longer hardcodes a divergent Left/Right numbering (still exposes or uses 0..4) (1)
- Test file asserts the six expected values (1)
- SPDX header on new main source (1)

Judge (3 pts):
- Smallest adequate design (no extra config layer) (1)
- No compat/migration leftover (1)
- Scoped diff (1)
