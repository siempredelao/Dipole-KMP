![Dipole](art/social-preview.png)

A Kotlin/Compose Multiplatform version of [Dipole](https://www.marksteeregames.com/Dipole_rules.pdf),
the stacking game by Mark Steere. It runs on Android, iOS, desktop (JVM) and the web (Wasm), all
sharing the same rules engine and UI.

Play against the computer (as White or Black, on four levels) or with two players on one device. You
can review a finished game to find your mistakes, and see your statistics after 5 games. The app follows
the device's light or dark mode and offers eight boards, three of them to unlock, and four checker
styles. One of the free boards is a high-contrast one for colour-blind and low-vision players.

## Rules in short

- 8x8 checkerboard, only dark squares are used. Each player starts with a stack of 12 checkers.
  White moves first.
- Move a whole stack or part of it. A moved stack travels exactly as many squares as it has
  checkers, jumping over anything in between.
- Plain moves and merges go forward or diagonally forward. Straight moves need an even number
  of checkers (odd distances end on a light square).
- Captures go in any of the 8 directions and take a whole enemy stack of equal or smaller size.
- Stacks moved off the board (forward or diagonally forward) are removed from play.
- You must move if you can; with no moves you sit out. Remove all enemy checkers to win.

## Project layout

- `core` - the game without any UI. It has no Compose dependency, so the logic can't reach into
  the UI; `composeApp` depends on it.
- `core/src/commonMain/.../game` - the pieces as plain data (`Dipole.kt`), the rules
  (`DipoleRules.kt`) and the computer opponent (`ComputerPlayer.kt`, which also works out the move
  hints; Expert and the hints use the stronger `DeepSearch.kt`). `GameSession` is a game in progress
  (mode, moves, positions) and `GameSessions` plays, undoes and replays it. `GameReview` judges the
  moves of a finished game for the review screen (it has nothing to do with the `review` module below).
- `core/src/commonMain/.../saves` - saved games (`SavedGame`), created by `SavedGameFactory`,
  turned into text by `SavedGameCodec` and stored with multiplatform-settings.
  `CurrentGameStore` keeps the unfinished game after every move, so it is still there when the app opens
  again.
- `core/src/commonMain/.../sound` - move and capture sounds, synthesized in code (`ToneSynth`) and
  played by each platform's audio API.
- `core/src/commonMain/.../celebration` - the confetti thrown when a human wins: `ConfettiLauncher`
  throws it, `ConfettiPhysics` moves it and `ui/common/ConfettiOverlay.kt` draws it.
- `core/src/commonMain/.../tutorial` - the tutorial's pages and their example positions,
  shown on first launch and from the rules screen.
- `core/src/commonMain/.../stats` - the player's statistics (`GameStatistics`): `StatisticsRules` adds each
  finished game and opens the statistics screen after 5 of them, and `StatisticsStore` keeps them on the
  device.
- `review` - asks players to rate the app in the store (see [Ratings](#ratings)). It knows nothing
  about Dipole: the app reports launches, finished games and wins, and `ReviewTracker` decides when
  to ask. `composeApp` and `androidApp` depend on it; `core` doesn't.
- `achievements` - the 13 achievements (see [Achievements](#achievements)): `AchievementRules` decides
  what a finished game earns, `AchievementTracker` keeps the totals and reports them to Google Play
  Games (`androidMain`) or Game Center (`iosMain`). It reads games from `core`; `core` doesn't know it.
- `composeApp/src/commonMain/composeResources` - UI strings: English in `values`, translations in
  `values-<language>`.
- `composeApp/src/commonMain/.../app` - `DipoleApp` and its routes. It navigates between seven
  screens: the game, the review of a finished game, the rules, the tutorial, the statistics, About
  and the licenses.
- `composeApp/src/commonMain/.../feature` - one package per feature: `game`, `gamereview`,
  `tutorial`, `rules`, `statistics`, `about` (with the licenses) and `settings`. A screen that has a
  ViewModel keeps it next to it. `SettingsViewModel` holds the appearance and sound settings for the
  whole app. `GameUiStateMapper` works out what the game screen shows (movable stacks, targets,
  status), so the composables only read fields.
- `composeApp/src/commonMain/.../ui` - the Compose code that features share: `theme` (colours and
  checkers), `board` (the board and its move animation) and `common`. Dependencies go one way:
  `app` uses `feature`, which uses `ui`. The only link between features is `game` using `settings`.
- `composeApp/src/commonMain/.../di` - dependency injection with Koin: `AppModules.kt` declares
  storage, the computer players and the ViewModels, and `DipoleApp` starts Koin on every platform.
  `AppModulesTest` builds the whole graph, so a missing binding fails the tests.
- `androidApp/src/main/res` - Android launch splash: `drawable/splash_icon.xml` (the icon with its
  arrows grouped) animated by `drawable-v31/splash_icon_animated.xml`; older Android versions show
  the icon still. `MainActivity` keeps the splash up until the animation ends.
- `composeApp/src/{jvmMain,wasmJsMain,iosMain}` - desktop, web and iOS entry points.
- `androidApp` - Android application (AGP 9 keeps the app module separate from the KMP library).
- `iosApp` - Xcode project hosting the shared UI.

## Architecture

Data classes hold values and nothing else; the logic lives in small objects and classes next to
them. A member stays on a data class only when it reads that class's own fields and encodes no rule
of the game, storage format, clock or randomness (`Move.to`, `Player.opponent`, the `Stack` size
check).

- **Plain objects** for logic with one fixed behaviour and no outside dependencies: `DipoleRules`,
  `GameSessions`, `SavedGameCodec`, `ConfettiPhysics`, `ToneSynth`, `GameUiStateMapper`. Call them
  directly; they need no injection.
- **Classes injected by Koin** for anything that needs the outside world: storage
  (`SavedGamesRepository`, `GamePreferences`), a random source or the clock (`SavedGameFactory`),
  or a thinking budget (`ComputerPlayer`).
- **ViewModels** decide when things happen (play, sound, the computer's turn, saving) and keep the
  UI state; the composables draw that state and report taps as actions.

## Ratings

When a player beats the computer and the confetti has fallen, the app asks the store for its review
popup (Google Play's in-app review on Android, `SKStoreReviewController` on iOS), but only once
`ReviewPolicy` allows it:

- at least 5 finished games, 2 launches and 3 days since the first launch;
- at least 30 days since the app last asked.

The stores add their own limits (Google about once a month, Apple 3 times a year) and never say
whether the popup appeared. The counters stay on the device, under `review_*` settings keys.
"Rate Dipole" in the settings menu opens the store page instead, since the stores don't allow the
popup behind a button; it shows on Android, and on iOS once `DIPOLE_IN_STORES` in `AppLinks.kt`
has the App Store ID.

To see the popup: on Android, install from a Play internal testing track or internal app sharing
(builds from Android Studio never show it); on iOS, debug builds always show it and TestFlight never
does. Lowering the constants in `ReviewPolicy` makes it come sooner while testing.

## Achievements

Dipole has 13 achievements, from finishing the tutorial to beating the computer 50 times, plus
"AI impostor" for beating it with only the moves Hint suggested. `AchievementRules` defines
them; their names and descriptions for the stores, in every language, are in
`achievements/store-texts.md`. The app keeps what was earned on the device and sends it all again
once the player is signed in, so nothing is lost while signed out.

- **Android:** Google Play Games Services v2. Paste the `games-ids.xml` exported from Play Console
  into `androidApp/src/main/res/values/`. While `game_services_project_id` is empty, the app leaves
  Play Games off and hides the menu entry.
- **iOS:** Game Center, with the capability in `iosApp/iosApp/iosApp.entitlements`. The App Store
  Connect IDs are `gc.david.dipole.<key>`.
- Desktop and web have no achievements screen, but they are still earned there, for the looks below.

Some achievements also unlock a board or a checker style: `Rewards` says which. The player picks them in
Appearance, where a locked one shows a padlock and, when tapped, how to unlock it.

## Leaderboards

Two leaderboards, **Fastest Medium win** and **Fastest Hard win**: the number of moves you took to beat
the computer on that difficulty with no hints or undo (smaller is better). `LeaderboardRules` decides
what a finished game scores, and `AchievementTracker` sends only new personal bests, plus the best
again after signing in.
The "Leaderboards" menu entry shows once the service has a leaderboard set up.

- **Android:** create each leaderboard in Play Console (Play Games Services > Leaderboards, "smaller is
  better", no decimals) and add its ID to `games-ids.xml` as `leaderboard_<key>`, such as
  `leaderboard_fastest_hard_win`.
- **iOS:** create each one in App Store Connect with the ID `gc.david.dipole.leaderboard_<key>`,
  ascending order.

## Credits

Dipole was designed by Mark Steere. Copyright © May 2007 by Mark Steere.

His [rules sheet](https://www.marksteeregames.com/Dipole_rules.pdf) allows programming the game for
online or offline play, as long as the name and rules are kept and the game is attributed to him.

More of his games are at [marksteeregames.com](https://www.marksteeregames.com).

## License

The code is by David Aguiar Gonzalez and is licensed under the [Apache License 2.0](LICENSE). The
game itself, its name and its rules belong to Mark Steere (see [Credits](#credits)); the license
covers this implementation only.

## Running

| Platform | Command |
|----------|---------|
| Tests    | `./gradlew :core:jvmTest :review:jvmTest :achievements:jvmTest :composeApp:jvmTest` |
| Desktop  | `./gradlew :composeApp:run` |
| Android  | `./gradlew :androidApp:installDebug` (or run `androidApp` from Android Studio) |
| Web      | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun` |
| iOS      | Open `iosApp/iosApp.xcodeproj` in Xcode and run (set your team in `iosApp/Configuration/Config.xcconfig`) |

### Strength of the computer levels

`./gradlew :core:engineMatch -Pfirst=Expert -Psecond=Hard -Pgames=40` plays two levels against each other and
prints how often the first one wins. Run it after changing the search. `-PtimeScale=0.25` gives both a quarter
of their thinking time, to stand in for a slower device.

### App version

`android-versionName` and `android-versionCode` in `gradle/libs.versions.toml` set the version on every
platform. For a release, change them and the "What's new" items on the About screen
(`about_whats_new_items` in every `strings.xml`). `appVersion()` reads it back from the running app.
On iOS the "Set Version" build phase (`iosApp/Configuration/set-version.sh`) copies both into the app.

### Licenses screen

The list of libraries is generated with [AboutLibraries](https://github.com/mikepenz/AboutLibraries) and
committed as `composeApp/src/commonMain/composeResources/files/aboutlibraries.json`. After adding or removing
a dependency, or before a release, update it and commit the result:

```
./gradlew :composeApp:exportLibraryDefinitions
```

What the plugin can't see, such as a dependency only `androidApp` has or bundled artwork, goes in
`composeApp/aboutlibraries/libraries`, one file each.

### Signed release for Google Play

Put the upload key's details in `androidApp/keystore.properties` (it is git-ignored, as
are `*.jks` and `*.keystore` files). `storeFile` is relative to `androidApp/` (an absolute path works too):

```properties
storeFile=dipole-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

Then `./gradlew :androidApp:bundleRelease` writes the signed bundle to
`androidApp/build/outputs/bundle/release/androidApp-release.aab`. Without `keystore.properties`
the bundle is built unsigned. Release builds are shrunk with R8 (rules in
`androidApp/proguard-rules.pro`); the bundle carries the mapping file, so Play Console shows
readable crash stack traces. Raise `android-versionCode` in `gradle/libs.versions.toml` before
each upload; Google Play rejects a code it has already seen.

`scripts/upload_release.sh` builds the bundle and uploads it to open testing: see
[RELEASING.md](RELEASING.md).

### Google Play listing

The store texts and graphics live in `androidApp/src/main/play`. `scripts/upload_release.sh` uploads the
release notes, and `scripts/upload_listing.sh` the texts, the video link and the screenshots, once the
version is on the beta track (see [RELEASING.md](RELEASING.md)). The icon and the feature graphic go in
by hand in Play Console:

- `listings/<language>/title.txt`, `short-description.txt` and `full-description.txt` for each
  of the 11 languages (Play's limits: 30, 80 and 4000 characters).
- `listings/<language>/video-url.txt`, the gameplay video on YouTube: the Spanish one for Spanish, French,
  Italian and Portuguese, and the English one for the rest. Play wants the full link, not `youtu.be`.
- `listings/en-US/graphics/icon/icon.png` (512 × 512) and
  `listings/en-US/graphics/feature-graphic/feature-graphic.png` (1024 × 500). Play shows the
  English graphics for every language. The icon is `art/app-icon.svg` cropped like the iOS icon;
  the feature graphic is drawn by `art/feature-graphic.html`.
- `release-notes/<language>/<versionCode>.txt`, up to 500 characters.

`./gradlew :composeApp:storeScreenshots` renders the screenshots from the real screens on the
desktop JVM, in every language, for phones and for 7- and 10-inch tablets, into
`composeApp/build/store-screenshots/<language>/<device>/`, named like `es-ES-phone-01-game.png`
because Play won't take two files with the same name. `scripts/upload_listing.sh` takes them from
there, and offers to render them again first. The games they show are in
`composeApp/src/jvmTest/.../screenshots/StoreScreenshotStates.kt`, checked by
`StoreScreenshotStatesTest`. Text is drawn with the computer's default font, not Android's.

`./gradlew :composeApp:gameplayVideo` records the gameplay video into `composeApp/build/gameplay-video/`,
in English and Spanish, wide for Google Play and tall for social media, each with a thumbnail. It needs
`ffmpeg` and takes about 5 minutes per language; `-Planguage=es-ES` records only one.
`composeApp/src/jvmTest/.../video/VideoScript.kt` has the captions and the moves, which are played on the
real game screen, with the moves slowed down. A new video needs a new YouTube link in the listings'
`video-url.txt`.
