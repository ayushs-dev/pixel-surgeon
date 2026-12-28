#!/bin/bash
# Installs what build.sh needs on Ubuntu 24.04. Android Studio is not needed.
set -euo pipefail
cd "$(dirname "$0")"
sudo=""; [ "$(id -u)" = 0 ] || sudo=sudo
$sudo apt-get update
$sudo apt-get install -y --no-install-recommends openjdk-21-jdk-headless aapt apksigner zipalign dalvik-exchange curl
V=14-robolectric-10818077
mkdir -p tools
[ -f tools/android-all.jar ] || curl -fL -o tools/android-all.jar \
  "https://repo1.maven.org/maven2/org/robolectric/android-all/$V/android-all-$V.jar"
echo "94b1490a891e9be559aa35c87cd8a0c163f32d83  tools/android-all.jar" | sha1sum -c -
