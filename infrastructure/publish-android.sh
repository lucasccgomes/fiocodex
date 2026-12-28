#!/usr/bin/env bash
# Run from the repository root on the signing computer after reviewing main.
set -euo pipefail
: "${ANDROID_HOME:?Set ANDROID_HOME}"
: "${FIO_CERT_SHA256:?Set the trusted signing certificate fingerprint}"
repo=lucasccgomes/fiocodex
tools="$ANDROID_HOME/build-tools/${BUILD_TOOLS:-37.0.0}"
head=$(git rev-parse HEAD)
[[ -z $(git status --porcelain) && "$(git branch --show-current)" == main ]]
[[ $(git ls-remote origin refs/heads/main | cut -f1) == "$head" ]]
(cd android && "${GRADLE:-gradle}" -PpilotSigning=true :app:testDebugUnitTest :app:assembleRelease)
apk=android/app/build/outputs/apk/release/app-release.apk
cert=$("$tools/apksigner" verify --print-certs "$apk" | awk '/certificate SHA-256 digest:/ {print $NF}' | sort -u)
[[ "$cert" == "$FIO_CERT_SHA256" ]] || { echo "Certificado diferente do piloto." >&2; exit 1; }
info=$("$tools/aapt" dump badging "$apk")
grep -q "^package: name='br.com.fiocodex.app'" <<<"$info"
if grep -q '^application-debuggable' <<<"$info"; then exit 1; fi
tag=$(sed -n "s/^package: .*versionName='\([^']*\)'.*/v\1/p" <<<"$info")
[[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ && "$tag" == "${1:?Expected tag vX.Y.Z}" ]]
[[ -z $(git status --porcelain) && $(git rev-parse HEAD) == "$head" ]]
dest="android/app/build/FioCodex-$tag.apk"
cp "$apk" "$dest"
sha256sum "$dest"
manifest=android/app/build/fiocodex-update.json
printf '{"tag_name":"%s","size":%s,"sha256":"%s"}\n' "$tag" "$(stat -c %s "$dest")" "$(sha256sum "$dest" | cut -d' ' -f1)" > "$manifest"
gh release create "$tag" "$dest" "$manifest" --repo "$repo" --target "$head" --title "FioCodex $tag" --notes-file "${2:?Release notes file}"
