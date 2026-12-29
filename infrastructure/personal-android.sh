#!/usr/bin/env bash
# Assemble outside the checkout. No signing credentials or images enter Git.
set -euo pipefail
root=$(git rev-parse --show-toplevel)
atlas=$(realpath "$1")
private=$(realpath -m "$2")
case "$private/" in "$root/"*) echo "Use a private directory outside Git"; exit 1;; esac
umask 077
mkdir -p "$private"
work=$(mktemp -d "$private/android.XXXXXX")
git -C "$root" archive HEAD:android | tar -x -C "$work"
cd "$work"
res=app/src/main/res/drawable-nodpi
mkdir -p "$res"
for i in {0..8}; do
    ffmpeg -nostdin -loglevel error -i "$atlas" -vf "crop=iw/3:ih/3:$((i%3))*iw/3:$((i/3))*ih/3,scale=288:288" -frames:v 1 "$res/pose_$i.png"
done
python3 - <<'PY'
from pathlib import Path
p=Path("app/build.gradle.kts")
s=p.read_text().replace('"PERSONAL_ICONS", "false"', '"PERSONAL_ICONS", "true"')
assert '"PERSONAL_ICONS", "true"' in s
p.write_text(s)
p=Path("app/src/main/AndroidManifest.xml")
s=p.read_text().replace('@drawable/ic_launcher','@drawable/pose_0')
a=s.index('            <intent-filter>', s.index('android:name=".MainActivity"'))
b=s.index('        </activity>',a)
intent=s[a:b]
aliases=[]
for name,i in [('Happy',0),('Attention',4),('Sleep',5),('Surprise',6),('Celebrate',3),('Curious',2),('Wave',8)]:
    aliases.append(f'''        <activity-alias android:name=".Launcher{name}" android:targetActivity=".LauncherEntryActivity"
            android:enabled="{str(i==0).lower()}" android:exported="true"
            android:icon="@drawable/pose_{i}" android:roundIcon="@drawable/pose_{i}" android:label="@string/app_name">
{intent}        </activity-alias>''')
p.write_text(s[:a]+'        </activity>\n'+'\n'.join(aliases)+'\n    </application>\n</manifest>\n')
PY
"${GRADLE:-gradle}" --max-workers=3 -PpilotSigning=true :app:testDebugUnitTest :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk "$private/FioCodex-personal.apk"
