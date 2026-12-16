# Dipole

A Kotlin/Compose Multiplatform board game for Android, iOS, desktop and the web. Read [README.md](README.md) for the
project layout, the architecture rules and the commands to build, run and test.

## Working rules

- **Commits:** never commit or push without the user's approval, each time. Show the diff in the reply first, then ask.
- **Releases:** "prepare for release" means phase 1 of [RELEASING.md](RELEASING.md). Suggest the version name and ask the
  user to confirm it. Only the user runs a real upload to Google Play; `--validate-only` is fine.
- **Android testing:** never use the emulator the user has running. Create a temporary emulator on its own
  port, pass its serial to every `adb` command, and stop only that one.

## Easy to miss

- The app speaks 11 languages, in 12 folders: `values-nb` and `values-no` must stay identical. A new or changed string
  goes in all of them.
- New source files start with the same licence header as the others, which credits Mark Steere for the game.
- After adding or removing a dependency, run `./gradlew :composeApp:exportLibraryDefinitions`.
- If a change affects what data is stored or sent, `PRIVACY.md` and the iOS `PrivacyInfo.xcprivacy` may need it too.
- On the About screen, the developer's note is the user's own wording: don't reword it.
