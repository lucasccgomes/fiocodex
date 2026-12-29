# Invoked only by the locally managed build service.
bt=/sdk/build-tools/37.0.0
safe=(docker run "${opts[@]}" -e JAVA_TOOL_OPTIONS=-Duser.home=/tmp -v "$job/out:/out" -w /out)
"${safe[@]}" --entrypoint "$bt/aapt" "$JAVA_IMAGE" dump badging unsigned.apk > "$job/info"
grep -Fq "package: name='br.com.fiocodex.app' versionCode='$code' versionName='$version'" "$job/info"
! grep -q '^application-debuggable' "$job/info" || exit 1
"${safe[@]}" --entrypoint "$bt/aapt" "$JAVA_IMAGE" dump resources unsigned.apk > "$job/res"
[[ $(grep -Ec 'spec resource .*:drawable/pose_[0-8]:' "$job/res") == 9 ]]
"${safe[@]}" --entrypoint "$bt/aapt" "$JAVA_IMAGE" dump xmltree unsigned.apk AndroidManifest.xml > "$job/xml"
for pose in Happy Attention Sleep Surprise Celebrate Curious Wave; do grep -Fq "br.com.fiocodex.app.Launcher$pose" "$job/xml"; done
if grep -q 'MascotWidget' "$job/xml"; then exit 1; fi
"${safe[@]}" -v "$PWD/sign:/keys:ro" --entrypoint "$bt/apksigner" "$JAVA_IMAGE" sign --ks /keys/pilot.jks --ks-pass file:/keys/pass --out signed.apk unsigned.apk
"${safe[@]}" --entrypoint "$bt/apksigner" "$JAVA_IMAGE" verify --print-certs signed.apk > "$job/certs"
[[ $(awk '/certificate SHA-256 digest:/ {print $NF}' "$job/certs") == "$CERT" ]]
digest=$(sha256sum "$job/out/signed.apk" | cut -d' ' -f1)
echo "Verified v$version $digest"
if [[ "${PREVIEW:-0}" != 1 ]]; then
  docker run --rm -i --read-only --network none --cap-drop ALL --security-opt no-new-privileges --user 10001:10001 -v fiocodex_updates:/releases -v "$PWD/ops/publish.py:/publish.py:ro" --entrypoint python "$PY_IMAGE" -B /publish.py "v$version" "$digest" "$head" "$code" < "$job/out/signed.apk"
  echo "$head $code ${version##*.}" > state.next
  mv state.next state
fi
