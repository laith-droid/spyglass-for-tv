#!/usr/bin/env bash
# Builds the app and runs the remote-control test on an Android TV emulator, all in containers, on any Linux machine
# with Docker and /dev/kvm. Needs about 6 GB of free memory and 10 GB of disk. Nothing is installed on the machine.
#
#   ci/emulator/run.sh <work folder> <spyglass source folder> [older.apk]
#
# The work folder keeps the SDK, Gradle and the results (shots/). The Spyglass source is a copy of
# spyglass-for-jellyfin: its demo is the server. With older.apk, updating from that app is tested too.
# DOCKER="sudo docker" if your user can't use Docker directly.
set -euo pipefail
work=$(mkdir -p "$1" && cd "$1" && pwd); spyglass=$(cd "$2" && pwd); old=${3:-}
app=$(cd "$(dirname "$0")/../.." && pwd); docker=${DOCKER:-docker}; me=$(id -u):$(id -g)
demo=spyglass-tv-demo; tv=spyglass-tv-emulator; image=spyglass-tv-emulator
stop() { $docker stop -t 3 $tv $demo >/dev/null 2>&1 || true; }
trap stop EXIT; stop
mkdir -p "$work"/{sdk,user,gradle}; rm -rf "${work:?}/shots"; mkdir "$work/shots"
rm -f "$work/old.apk"; [ -z "$old" ] || cp "$old" "$work/old.apk"
$docker build -q -t $image "$app/ci/emulator" >/dev/null
# A test build is always a public build: no address and no release key, whatever this folder has.
for private in config.local keystore.properties; do
  [ ! -e "$app/$private" ] || { echo "Run this from a copy without $private (git archive HEAD | tar x -C ...)" >&2; exit 1; }
done
$docker run --rm --cpus 6 -m 5g -u "$me" -v "$app":/src -v "$work":/w -w /src -e HOME=/w/user -e GRADLE_USER_HOME=/w/gradle \
  -e ANDROID_USER_HOME="${KEY_HOME:-/w/user/.android}" ${KEY_HOME:+-v "$KEY_HOME":"$KEY_HOME"} $image bash /src/ci/emulator/build.sh
$docker run -d --rm --name $demo --cpus 2 -m 1500m -u "$me" -e HOME=/tmp -v "$spyglass":/s -w /s/frontend node:22-bookworm \
  sh -c '[ -d node_modules ] || npm ci --silent; exec npx vite --config vite.demo.config.ts --host 0.0.0.0 --port 5173' >/dev/null
for _ in $(seq 90); do $docker exec $demo curl -sf -o /dev/null localhost:5173/ && break; sleep 2; done
$docker run --rm --name $tv --network container:$demo --device /dev/kvm --group-add "$(stat -c %g /dev/kvm)" --cpus 6 -m 6g \
  --shm-size 1g -u "$me" -v "$app":/src:ro -v "$work":/w -e HOME=/w/user -e ANDROID_HOME=/w/sdk -e ANDROID_AVD_HOME=/w/user/avd \
  $image bash /src/ci/emulator/test.sh
