from pathlib import Path
p=Path("app/build.gradle.kts")
s=p.read_text().replace('"PERSONAL_ICONS", "false"', '"PERSONAL_ICONS", "true"')
assert '"PERSONAL_ICONS", "true"' in s
import re,sys
code,version=sys.argv[1:]
s,n=re.subn(r'versionCode = [0-9]+','versionCode = '+code,s)
assert n==1
s,n=re.subn(r'versionName = "[0-9.]+"','versionName = "'+version+'"',s)
assert n==1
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
