#!/usr/bin/env bash
# Copyright (c) 2026 David Aguiar Gonzalez
#
# Dipole, the game and its rules, was designed by Mark Steere
# (Copyright (c) May 2007 by Mark Steere, https://www.marksteeregames.com).
# This code, an implementation of the game, was developed by David Aguiar Gonzalez.
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
# http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

# Builds the signed app bundle and uploads it with its release notes to Google
# Play's open testing, in one Play edit, so both go up or neither does. Play
# reviews it before the testers get it. There is no option for another track:
# promote it to production in Play Console.
#
#   scripts/upload_release.sh
#   scripts/upload_release.sh --validate-only
#   scripts/upload_release.sh --stage-only /tmp/release
#
# --validate-only   sends everything to Play to be checked, and changes nothing.
# --stage-only DIR  builds what would be uploaded in DIR, and stops. It needs no
#                   Play key, and does not check the commit.
#
# The version is the one in gradle/libs.versions.toml, and its notes are
# androidApp/src/main/play/release-notes/<language>/<versionCode>.txt.
# PLAY_JSON_KEY is the service account's key file. See RELEASING.md.
set -euo pipefail

cd "$(dirname "$0")/.."

package_name=gc.david.dipole
track=beta # What Play's API calls open testing.
listings=androidApp/src/main/play/listings
release_notes=androidApp/src/main/play/release-notes
max_characters=500 # Play's limit for the notes of one language.
bundle=androidApp/build/outputs/bundle/release/androidApp-release.aab
keystore_properties=androidApp/keystore.properties
validate_only=false
stage_only=''

# supply reads its options from these too, so one set in the shell could change
# what is sent, or to which track.
unset "${!SUPPLY_@}"

fail() {
  echo "$*" >&2
  exit 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --validate-only) validate_only=true ;;
    --stage-only)
      stage_only="${2:?--stage-only needs a folder}"
      # The script may be run from another folder than the root.
      [[ "$stage_only" == /* ]] || fail '--stage-only needs an absolute path.'
      shift
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 2
      ;;
  esac
  shift
done
[[ "$validate_only" == false || -z "$stage_only" ]] ||
  fail '--validate-only and --stage-only cannot be used together.'

# Sets version_code and version_name.
read_version() {
  version_code=$(sed -n 's/^android-versionCode = "\([0-9]*\)"$/\1/p' gradle/libs.versions.toml)
  version_name=$(sed -n 's/^android-versionName = "\(.*\)"$/\1/p' gradle/libs.versions.toml)
  [[ -n "$version_code" && -n "$version_name" ]] ||
    fail 'Could not read the version from gradle/libs.versions.toml.'
}

# The commit that is uploaded has to be the pushed release commit, so that the
# tag is on what was shipped.
check_commit() {
  [[ -z "$(git status --porcelain)" ]] || fail 'The working tree has uncommitted changes.'
  local expected="Release version $version_name (build $version_code)"
  [[ "$(git log -1 --format=%s)" == "$expected" ]] || fail "The last commit is not \"$expected\"."
  git fetch --quiet origin main
  git merge-base --is-ancestor HEAD FETCH_HEAD || fail 'The last commit is not pushed to main.'
}

require_play_access() {
  command -v fastlane >/dev/null || fail 'fastlane is not installed: see RELEASING.md.'
  [[ -n "${PLAY_JSON_KEY:-}" ]] || fail 'Set PLAY_JSON_KEY to the service account key file.'
  [[ -r "$PLAY_JSON_KEY" ]] || fail "Cannot read the key file: $PLAY_JSON_KEY"
}

# Every language with a listing needs notes: supply sends an empty text for one
# without them.
stage_notes() {
  local stage="$1" folder language notes characters
  for folder in "$listings"/*/; do
    language=$(basename "$folder")
    notes="$release_notes/$language/$version_code.txt"
    [[ -f "$notes" ]] || fail "Missing release notes: $notes"
    grep -q '[^[:space:]]' "$notes" || fail "Empty release notes: $notes"
    characters=$(LC_ALL=C.UTF-8 wc -m <"$notes")
    ((characters <= max_characters)) ||
      fail "Too long ($characters of $max_characters characters): $notes"
    mkdir -p "$stage/$language/changelogs"
    cp "$notes" "$stage/$language/changelogs/"
  done
}

keystore_property() {
  sed -n "s/^$1=//p" "$keystore_properties"
}

# The SHA-256 of the certificates in keytool's answer, one per line. keytool
# answers in the language of the system unless told otherwise.
keytool_sha256() {
  keytool -J-Duser.language=en "$@" | sed -n 's/^[[:space:]]*SHA256: //p' | sort -u
}

# Play rejects a bundle that is unsigned or signed with another key.
check_signature() {
  local store_file expected actual
  store_file=$(keystore_property storeFile)
  # Gradle reads a relative path from the app module.
  [[ "$store_file" == /* ]] || store_file="androidApp/$store_file"
  expected=$(
    KEYSTORE_PASSWORD=$(keystore_property storePassword) \
      keytool_sha256 -list -v -keystore "$store_file" \
      -alias "$(keystore_property keyAlias)" -storepass:env KEYSTORE_PASSWORD
  ) || fail "Could not read the key in $keystore_properties."
  [[ -n "$expected" ]] || fail "Could not read the key in $keystore_properties."
  actual=$(keytool_sha256 -printcert -jarfile "$bundle") || fail "Could not read $bundle."
  [[ -n "$actual" ]] || fail "The bundle is not signed: $bundle"
  [[ "$actual" == "$expected" ]] ||
    fail "The bundle is not signed with the key in $keystore_properties: $bundle"
}

build_bundle() {
  [[ -f "$keystore_properties" ]] || fail "Missing $keystore_properties: see README.md."
  ./gradlew :androidApp:bundleRelease
  check_signature
}

# Stops unless someone at a terminal types the version name.
confirm_upload() {
  [[ -t 0 && -t 1 ]] || fail 'An upload has to be run in a terminal.'
  local answer
  echo "This uploads $version_name ($version_code) to open testing, with its notes."
  read -r -p "Type the version name ($version_name) to upload: " answer
  [[ "$answer" == "$version_name" ]] || fail 'Not uploaded.'
}

read_version

if [[ -n "$stage_only" ]]; then
  mkdir -p "$stage_only"
  [[ -z "$(ls -A "$stage_only")" ]] || fail "The folder is not empty: $stage_only"
  stage_notes "$stage_only"
  build_bundle
  cp "$bundle" "$stage_only/"
  echo "Staged $version_name ($version_code) in $stage_only"
  exit 0
fi

require_play_access
check_commit
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
stage_notes "$stage"
[[ "$validate_only" == true ]] || confirm_upload
build_bundle

# The flags are explicit because supply also picks up any APK, bundle or text it
# finds by itself.
fastlane supply \
  --package_name "$package_name" \
  --json_key "$PLAY_JSON_KEY" \
  --aab "$bundle" \
  --metadata_path "$stage" \
  --track "$track" \
  --release_status completed \
  --skip_upload_apk \
  --skip_upload_metadata \
  --skip_upload_images \
  --skip_upload_screenshots \
  --validate_only "$validate_only"
