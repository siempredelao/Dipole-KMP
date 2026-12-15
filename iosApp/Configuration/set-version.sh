#!/bin/sh
# Gives the built app the version in gradle/libs.versions.toml, which every platform shares.
# Run by the "Set Version" build phase in Xcode, once the app's Info.plist has been written.
set -eu

versions="$SRCROOT/../gradle/libs.versions.toml"
plist="$TARGET_BUILD_DIR/$INFOPLIST_PATH"

# Prints the value of the entry named $1, or fails the build if it isn't there.
read_version() {
    value=$(sed -n "s/^$1 *= *\"\([^\"]*\)\".*/\1/p" "$versions")
    if [ -z "$value" ]; then
        echo "error: $1 not found in $versions" >&2
        exit 1
    fi
    echo "$value"
}

name=$(read_version android-versionName)
code=$(read_version android-versionCode)
/usr/libexec/PlistBuddy -c "Set :CFBundleShortVersionString $name" -c "Set :CFBundleVersion $code" "$plist"
echo "Version $name ($code)"
