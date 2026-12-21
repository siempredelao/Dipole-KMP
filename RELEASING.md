# Releasing on Android

`scripts/upload_release.sh` builds the signed app bundle and uploads it with its release notes to Google Play's
open testing, the track Play's API calls `beta`. Promoting it to production is done by hand in Play Console.

A release has three phases. Each one starts only when the user asks for it.

## Phase 1: "prepare for release"

On `main`, with a clean working tree:

1. **Version:** raise `android-versionCode` by 1 in `gradle/libs.versions.toml`. Suggest a new `android-versionName`,
   with the reason, from the commits since the last `v*` tag, and ask the user to confirm it. **Never set the name
   without the user's approval.** Both are the version on every platform, not only Android.
2. **Privacy:** from the same commits, say whether `PRIVACY.md` and the Data safety form in Play Console still describe
   the app. Never change the policy without the user's approval.
3. **Texts, in all 11 languages:** write the English and Spanish first and get them approved, then translate the rest.
   - the "What's new" items on the About screen (`about_whats_new_items` in every `strings.xml`)
   - the Play release notes, in `androidApp/src/main/play/release-notes/<language>/<versionCode>.txt`, up to 500
     characters
4. **Libraries:** run `./gradlew :composeApp:exportLibraryDefinitions` and include the result if it changed.
5. **Tests:** run `./gradlew jvmTest`. If one fails, stop and report it.
6. **Commit**, once the user has seen the diff and approved it, one commit per task: the texts, the libraries if they
   changed, and so on. The version goes **last and alone**, as `Release version <name> (build <code>)`, because that is
   the commit that gets the tag. Then push `main`. The upload script only accepts that commit.

## Phase 2: upload

1. **Check it with Play**, which changes nothing there:
   ```bash
   scripts/upload_release.sh --validate-only
   ```
2. **Upload it.** Only the user does this, from a terminal. The script asks for the version name first, and Play reviews
   the version before the testers get it:
   ```bash
   scripts/upload_release.sh
   ```
3. **Store listing:** once the version is on the beta track, `scripts/upload_listing.sh` uploads the title, the
   descriptions, the video link and the screenshots in all 11 languages. Render the screenshots again first, then
   check everything with Play, which changes nothing there:
   ```bash
   ./gradlew :composeApp:storeScreenshots
   scripts/upload_listing.sh --validate-only
   ```
   Then upload them. Only the user does this, from a terminal, and the script asks for the version name first:
   ```bash
   scripts/upload_listing.sh
   ```
   There is one listing for every track, so the user publishes it in Play Console together with the version in
   production. `--skip-images` leaves the screenshots out. The icon and the feature graphic go in by hand in Play
   Console.
4. **Test it** from open testing. The user then promotes it to production in Play Console.

## Phase 3: once it is in production

1. **Tag** the release commit and push the tag:
   ```bash
   git tag -a v<name> -m "Dipole <name>" <commit>
   git push origin v<name>
   ```
2. **GitHub release:** pushing the tag starts the Release workflow, which creates the release and attaches the desktop
   installers. Its generated notes only list pull requests, so replace them with a description like the ones of earlier
   releases (`gh release view v1.1`), ending with the link to the full changelog:
   ```bash
   gh release edit v<name> --notes-file <file>
   ```

## Building without uploading

To see what would be uploaded without using the Play key, run `scripts/upload_release.sh --stage-only <folder>` with
the absolute path of a new folder.

## Setup

1. **Upload key:** `androidApp/keystore.properties`, described in the [README](README.md#signed-release-for-google-play).
2. **fastlane:** `gem install fastlane`. There is no Fastfile.
3. **Play access:** a Google Cloud service account with the "Google Play Android Developer API" enabled. In Play Console,
   under Users and permissions, it needs **Release apps to testing tracks** for Dipole, and **Manage store presence**
   for the store listing.
4. **Its JSON key:** keep it outside the repository, readable only by you, and export its path from your shell profile:
   ```bash
   export PLAY_JSON_KEY="<path to the key>"
   ```
