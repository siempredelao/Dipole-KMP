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

# Uploads the store listing to Google Play: the title, the two descriptions, the
# video link and the screenshots, in every language, in one Play edit. Run it once
# the version it describes is on the beta track. There is one listing for every
# track: it goes out when the changes are published in Play Console, together
# with the version. The icon and the feature graphic go in by hand in Play Console.
#
#   scripts/upload_listing.sh
#   scripts/upload_listing.sh --skip-images
#   scripts/upload_listing.sh --validate-only
#   scripts/upload_listing.sh --track production
#
# --skip-images     uploads only the texts and the video link.
# --track TRACK     a track that holds the version (default: beta).
# --validate-only   sends everything to Play to be checked, and changes nothing.
#
# The track and the version change nothing: supply only sends a listing along
# with a release, and stops with "Could not find release" if the track doesn't
# have this version. The texts are in androidApp/src/main/play/listings/<language>,
# and the version is the one in gradle/libs.versions.toml. The screenshots are
# rendered by ./gradlew :composeApp:storeScreenshots, and in a terminal the script
# offers to render them again first. PLAY_JSON_KEY is the service account's key
# file. See RELEASING.md.
set -euo pipefail

cd "$(dirname "$0")/.."

package_name=gc.david.dipole
listings=androidApp/src/main/play/listings
screenshots=composeApp/build/store-screenshots
min_screenshots=4
max_screenshots=8 # Play's limits for the screenshots of one device.
# Our folder for each device, and supply's.
declare -A supply_folder_of=(
  [phone]=phoneScreenshots
  [tablet-7-inch]=sevenInchScreenshots
  [tablet-10-inch]=tenInchScreenshots
)
track=beta
validate_only=false
skip_images=false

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
    --skip-images) skip_images=true ;;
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

# supply keeps Play's own screenshots for a device without any here, which would
# mix old and new ones, so every device needs them. supply uploads them in the
# order of their names, which start with their number.
stage_screenshots() {
  local stage="$1" language="$2" device folder pictures
  for device in "${!supply_folder_of[@]}"; do
    folder="$screenshots/$language/$device"
    pictures=("$folder"/*.png)
    [[ -f "${pictures[0]}" ]] ||
      fail "No screenshots in $folder: run ./gradlew :composeApp:storeScreenshots"
    ((${#pictures[@]} >= min_screenshots && ${#pictures[@]} <= max_screenshots)) ||
      fail "${#pictures[@]} screenshots, not $min_screenshots to $max_screenshots, in $folder"
    mkdir -p "$stage/$language/images/${supply_folder_of[$device]}"
    cp "${pictures[@]}" "$stage/$language/images/${supply_folder_of[$device]}/"
  done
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
    if [[ "$skip_images" == false ]]; then
      stage_screenshots "$stage" "$language"
    fi
  done
}

# In a terminal, says how old the screenshots are and offers to render them
# again. They come from the build folder, so they may be older than the code.
offer_to_render_screenshots() {
  [[ -t 0 && -t 1 ]] || return 0
  local oldest answer
  # Not head, which would stop sort early and fail the pipe.
  oldest=$(find "$screenshots" -name '*.png' -printf '%T@ %p\n' 2>/dev/null | sort -n | sed -n '1s/^[^ ]* //p')
  if [[ -n "$oldest" ]]; then
    echo "The oldest screenshot was rendered on $(date -r "$oldest" '+%-d %B %Y at %H:%M')."
  else
    echo 'There are no screenshots yet.'
  fi
  read -r -p 'Render them again first? [y/N] ' answer
  [[ "$answer" == [yY]* ]] || return 0
  # The task doesn't delete anything, so a screenshot no longer rendered would stay.
  rm -rf "$screenshots"
  ./gradlew :composeApp:storeScreenshots --quiet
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
[[ "$skip_images" == true ]] || offer_to_render_screenshots
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
stage_listing "$stage"
[[ "$validate_only" == true ]] || confirm_upload

image_arguments=(--sync_image_upload) # Screenshots Play already has are not sent again.
if [[ "$skip_images" == true ]]; then
  image_arguments=(--skip_upload_screenshots)
fi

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
  "${image_arguments[@]}" \
  --validate_only "$validate_only"
