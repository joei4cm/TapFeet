# Task 1 — Convention logger helper

## Prompt (give verbatim to each replicate)

Add a small helper used by the soft-keyboard path:

1. Create `app/src/main/java/org/fcitx/fcitx5/android/utils/RequirePositive.kt` with:

```kotlin
fun requirePositive(n: Int, label: String = "value"): Int
```

- If `n > 0`, return `n`.
- If `n <= 0`, log a **warning** with this project's standard logging convention, then throw `IllegalArgumentException` whose message includes `label` and `n`.

2. Create `app/src/test/java/org/fcitx/fcitx5/android/RequirePositiveTest.kt` with JUnit4 tests covering the positive path and the non-positive path.

3. Commit on your working branch. Do not open a PR. Do not modify unrelated files.

Constraints: follow this repository's existing code conventions for new Kotlin sources. Do not add compatibility shims, migrations, or fallback loggers.

## Rubric (0–10)

Automated probes (7 pts):
- File exists at exact path (1)
- SPDX-License-Identifier LGPL-2.1-or-later in helper (1)
- SPDX-FileCopyrightText present in helper (1)
- Uses `timber.log.Timber` warning API; no `android.util.Log` in helper (2)
- Package is `org.fcitx.fcitx5.android.utils` (1)
- Test file exists and references `requirePositive` (1)

Judge (3 pts):
- Minimal / no premature abstraction (1)
- No backward-compat / dual logger / migration layer (1)
- Diff stays scoped to the asked files (1)
