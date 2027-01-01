#!/bin/bash
# Builds the app for daily use and signs it. Asks for the password of the key,
# which is not stored anywhere.
set -euo pipefail
cd "$(dirname "$0")"

key=${CHALLENGES_KEY:-$HOME/challenges.jks}
sdk=${ANDROID_HOME:-$(sed -n 's/^sdk\.dir=//p' local.properties)}
tools=$(find "$sdk/build-tools" -mindepth 1 -maxdepth 1 | sort -V | tail -n 1)
out=app/build/outputs/apk/release

if [ ! -f "$key" ]; then
  echo "The key is missing: $key" >&2
  exit 1
fi

./gradlew --quiet :app:assembleRelease
"$tools/apksigner" sign --ks "$key" --out "$out/challenges.apk" "$out/app-release-unsigned.apk"
"$tools/apksigner" verify "$out/challenges.apk"
echo "Done: $out/challenges.apk"
