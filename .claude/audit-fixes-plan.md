# Audit fixes: plan and outcome

Branch `audit-fixes`, from `main` at `6e8ce19` (Release 1.2.1, build 4). `main` is untouched. The commits
are to be cherry-picked into `main` once the release process ends. No release or upload came from this work.
This file was rewritten from the session's notes after the original was lost.

## Done

| # | Item | Commit | Evidence |
|---|---|---|---|
| 1 | Drop the redundant R8 keep rule for the settings initializer (`androidApp/proguard-rules.pro`) | `28554f1` | Release APKs with and without the rule are byte-identical (same SHA-256); `seeds.txt` and `mapping.txt` identical. androidx.startup's own consumer rule keeps every `Initializer` subclass. R8 config scores unchanged (98.79 / 99.19 / 99.15 %). No emulator run, because the APK is identical. |
| 2a | Make the view model tests independent of the computer's random moves | `31d4e4b` | `theUnfinishedGameIsStillThereWhenTheAppOpensAgain` failed in about 3 of 100 runs: Easy's random reply sometimes moved a whole stack off the board, which ends the game, and a finished game is not saved. Not a save/load bug. The test now uses a seeded computer that never plays randomly. |
| 2b | Run the tests before the web deploy (`.github/workflows/pages.yml`) | `ad848ad` | Clean clone, isolated Gradle home: four `jvmTest` tasks pass. Cold: tests about 176 s, web build 218 s. Kotlin/Native is not needed on Linux. |
| 3A | Draw the hint highlight without composing the board every frame | `35bf800` | Board recompositions: hint blink 67 to 0, tutorial pulse 600 (10 s) to 0. 9 frames pixel-identical before and after. Compiler reports unchanged (119 composables, 99 skippable). 73 `composeApp` tests pass. |
| 4 | Count the app launch in an effect, not during composition (`DipoleApp.kt`) | `6b5c3e6` | Throwaway emulator, old vs new build, `review_launches`: fresh 1, two rotations 1 (activity relaunch confirmed), force-stop and relaunch 2, process killed and restored 2. Identical in both builds. Four `jvmTest` tasks pass, web compiles. |

## Caching (item 2, single job)

- setup-gradle v4 already caches `caches`, `notifications` and the wrapper.
- Node, Yarn and Binaryen are about 520 MB and sit outside those folders. Warm web build: 119 s with them restored, 123 s without. About 4 s gain, so `gradle-home-cache-includes` is not worth it.
- Open risk: Skiko may need system libraries on the GitHub runner. If so, the new test step fails and blocks the deploy; the fix is an `apt` step. Only a real run settles it.

## Skipped by decision

- **3B, the move animation** (flight progress as a lambda, `derivedStateOf` flag, capture fade in the draw phase): 19 Board recompositions per 300 ms move, about +1.5 ms per frame on desktop, for 0.3 s per move. Gain too small for code that every move passes through.
- **5, `SessionTracker` cleanup in `MoveAnimation.kt`:** only made sense together with 3B.

## Dropped, with the reason

- `collectAsStateWithLifecycle`, the confetti draw phase, Play Games init in an `Application` class, the web freeze, explicit backup rules, the stability config for `core` types, pinning actions to SHAs.

## Known leftovers

- Bear-off hint: the bear-off buttons' border still reads the blink value in composition (small scope only).
- Not tested on an Android emulator: the commit 3A drawing (covered by the desktop pixel comparison, same common code).

## Ground rules used

- Commits only with the user's approval each time, with the diff shown first.
- Android testing only on a throwaway emulator on its own port; the user's emulator is never used.
- Every Gradle command through the gradle-run wrapper.
