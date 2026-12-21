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

# Uploads the store listing to Google Play: the title, the two descriptions and
# the video link, in every language, in one Play edit. Run it once the version it
# describes is on the beta track. There is one listing for every track: it goes
# out when the changes are published in Play Console, together with the version.
# The graphics go in by hand in Play Console.
#
#   scripts/upload_listing.sh
#   scripts/upload_listing.sh --validate-only
#   scripts/upload_listing.sh --track production
#
# --track TRACK     a track that holds the version (default: beta).
# --validate-only   sends everything to Play to be checked, and changes nothing.
#
# The track and the version change nothing: supply only sends a listing along
# with a release, and stops with "Could not find release" if the track doesn't
# have this version. The texts are in androidApp/src/main/play/listings/<language>,
# and the version is the one in gradle/libs.versions.toml. PLAY_JSON_KEY is the
# service account's key file. See RELEASING.md.
set -euo pipefail

cd "$(dirname "$0")/.."

package_name=gc.david.dipole
listings=androidApp/src/main/play/listings
track=beta
validate_only=false

# supply reads its options from these too, so one set in the shell could change
# what is sent.
unset "${!SUPPLY_@}"

fail() {
  echo "$*" >&2
  exit 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --track)
      track="${2:?--track needs a track name}"
      shift
      ;;
    --validate-only) validate_only=true ;;
    *)
      echo "Unknown option: $1" >&2
      exit 2
      ;;
  esac
  shift
done

# Sets version_code and version_name.
read_version() {
  version_code=$(sed -n 's/^android-versionCode = "\([0-9]*\)"$/\1/p' gradle/libs.versions.toml)
  version_name=$(sed -n 's/^android-versionName = "\(.*\)"$/\1/p' gradle/libs.versions.toml)
  [[ -n "$version_code" && -n "$version_name" ]] ||
    fail 'Could not read the version from gradle/libs.versions.toml.'
}

require_play_access() {
  command -v fastlane >/dev/null || fail 'fastlane is not installed: see RELEASING.md.'
  [[ -n "${PLAY_JSON_KEY:-}" ]] || fail 'Set PLAY_JSON_KEY to the service account key file.'
  [[ -r "$PLAY_JSON_KEY" ]] || fail "Cannot read the key file: $PLAY_JSON_KEY"
}

# Copies one text to where supply looks for it, without the line break at its
# end. supply would keep what is on Play for a missing one, so that is an error.
stage_text() {
  local source="$1" target="$2" max_characters="$3" text
  [[ -f "$source" ]] || fail "Missing text: $source"
  text=$(<"$source")
  [[ "$text" == *[![:space:]]* ]] || fail "Empty text: $source"
  local LC_ALL=C.UTF-8 # To count characters, not bytes.
  ((${#text} <= max_characters)) ||
    fail "Too long (${#text} of $max_characters characters): $source"
  printf '%s' "$text" >"$target"
}

stage_listing() {
  local stage="$1" folder language
  for folder in "$listings"/*/; do
    folder=${folder%/}
    language=$(basename "$folder")
    mkdir -p "$stage/$language"
    # Play's limits, except for the link, where it only catches a mistake.
    stage_text "$folder/title.txt" "$stage/$language/title.txt" 30
    stage_text "$folder/short-description.txt" "$stage/$language/short_description.txt" 80
    stage_text "$folder/full-description.txt" "$stage/$language/full_description.txt" 4000
    stage_text "$folder/video-url.txt" "$stage/$language/video.txt" 200
  done
}

# Stops unless someone at a terminal types the version name.
confirm_upload() {
  [[ -t 0 && -t 1 ]] || fail 'An upload has to be run in a terminal.'
  local answer
  echo "This replaces the store listing with the one for $version_name ($version_code), for every track, once the changes are published."
  read -r -p "Type the version name ($version_name) to upload: " answer
  [[ "$answer" == "$version_name" ]] || fail 'Not uploaded.'
}

read_version
require_play_access
[[ -z "$(git status --porcelain -- "$listings")" ]] || fail 'The listing has uncommitted changes.'
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
stage_listing "$stage"
[[ "$validate_only" == true ]] || confirm_upload

# supply only sends a listing along with a release, which it looks up but does
# not change. The flags are explicit because it also picks up any APK, bundle or
# image it finds by itself.
fastlane supply \
  --package_name "$package_name" \
  --json_key "$PLAY_JSON_KEY" \
  --metadata_path "$stage" \
  --track "$track" \
  --version_code "$version_code" \
  --skip_upload_apk \
  --skip_upload_aab \
  --skip_upload_changelogs \
  --skip_upload_images \
  --skip_upload_screenshots \
  --validate_only "$validate_only"
