#!/bin/bash
set -euo pipefail
umask 077
cd "$HOME/.local/share/fiocodex-build"
exec 9>lock
flock -n 9 || exit 0
source ./settings
git --git-dir=src.git fetch -q --depth=1 https://github.com/lucasccgomes/fiocodex.git refs/heads/main
head=$(git --git-dir=src.git rev-parse FETCH_HEAD)
read -r old last patch < state
[[ $head != "$old" ]] || { echo "Already deployed"; exit 0; }
code=$((last+1))
version="0.2.$((patch+1))"
[[ $head =~ ^[0-9a-f]{40}$ && $last =~ ^[0-9]+$ && $patch =~ ^[0-9]+$ ]]
if git --git-dir=src.git ls-tree -r "$head:android" | grep -E '^(120000|160000) ' >/dev/null; then exit 1; fi
job=$(mktemp -d "$PWD/job.XXXXXXXX")
trap 'rm -rf -- "$job"' EXIT
mkdir "$job/src" "$job/home" "$job/out"
git --git-dir=src.git archive "$head:android" | tar -xf - -C "$job/src"
mkdir -p "$job/src/app/src/main/res/drawable-nodpi"
cp art/pose_[0-8].png "$job/src/app/src/main/res/drawable-nodpi/"
(cd "$job/src"; python3 ../../ops/prepare.py "$code" "$version")
opts=(--rm --network none --cap-drop ALL --security-opt no-new-privileges --read-only --user "$(id -u):$(id -g)" --tmpfs /tmp:rw,size=384m --pids-limit 320 --cpus=2 --memory=2400m --memory-swap=2400m -e HOME=/home/build -e ANDROID_HOME=/sdk -v "$PWD/sdk:/sdk:ro")
echo "Compiling $head v$version ($code)"
docker run "${opts[@]}" -v "$PWD/gradle:/gradle:ro" -v "$PWD/cache:/deps/modules-2:ro" -v "$job/home:/home/build" -v "$job/src:/src" -w /src -e GRADLE_RO_DEP_CACHE=/deps -e GRADLE_USER_HOME=/home/build/.gradle -e JAVA_TOOL_OPTIONS=-Duser.home=/home/build --entrypoint /gradle/bin/gradle "$JAVA_IMAGE" --offline --no-daemon --max-workers=1 -Dorg.gradle.jvmargs="-Xmx1152m -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8" -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest :app:assembleRelease >last-build.log 2>&1
file="$job/src/app/build/outputs/apk/release/app-release-unsigned.apk"
[[ -f $file && ! -L $file && $(realpath "$file") == "$file" ]]
cp "$file" "$job/out/unsigned.apk"
echo "Unsigned build ready"
# Before signing, ensure we still have the latest main revision.
current=$(git ls-remote --exit-code https://github.com/lucasccgomes/fiocodex.git refs/heads/main | cut -f1)
[[ $current == "$head" ]] || { echo "Superseded revision, waiting for next run"; exit 0; }
source ops/sign.sh
