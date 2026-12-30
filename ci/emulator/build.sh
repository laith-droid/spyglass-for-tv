#!/usr/bin/env bash
# Inside the container: Gradle 8.9 (checked against its published SHA-256), unit tests, lint, all builds.
set -euo pipefail
g=/w/gradle-8.9/bin/gradle
if [ ! -x $g ]; then
  curl -sfL -o /w/gradle.zip https://services.gradle.org/distributions/gradle-8.9-bin.zip
  echo "d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab  /w/gradle.zip" | sha256sum -c -
  unzip -q /w/gradle.zip -d /w
fi
$g --no-daemon -q :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:assembleDebug :app:assembleDebugAndroidTest
$g --no-daemon -q -Pplay :app:bundleRelease
# A private build of the same app, for the test that the public one can take its place.
mkdir -p /w/public && cp app/build/outputs/apk/release/app-release.apk /w/public/
$g --no-daemon -q -PspyglassUrl=http://10.0.2.2:5173 :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk /w/private.apk
cp /w/public/app-release.apk app/build/outputs/apk/release/app-release.apk
echo "build, unit tests and lint: ok"
