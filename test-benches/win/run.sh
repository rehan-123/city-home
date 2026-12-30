#!/bin/bash
# run.sh NAME ANSWERS [setup commands run in the state folder]
S=/home/claude/win/sim/s; K=/home/claude/win/run/$1
mkdir -p "$K"; cp /home/claude/win/kit/{CityHome.apk,on-stereo.sh,STEREO.bat} "$K"/
if [ -z "$KEEPSTATE" ]; then [ -d "$S" ] && mv "$S" "/home/claude/win/old-$(date +%s%N)"; mkdir -p $S/{pk,up,prop,data,tmp}
for p in com.autolauncher.motorcar com.htetznaing.adbotg com.android.printspooler com.android.printservice.recommendation com.android.dreams.basic com.android.bookmarkprovider com.android.providers.partnerbookmarks com.tw.bug.report com.dofun.dofunweather.main com.android.nfc com.tw.service; do echo on > $S/pk/$p; done
for p in com.android.systemui com.tw.service com.android.bluetooth com.tw.reverse com.zjinnova.zlink com.tw.bt; do touch $S/up/$p; done
printf 'MemTotal: 2000000 kB\nMemAvailable: 531456 kB\n' > $S/meminfo; echo 5.0.1 > $S/ver; echo OLDAPK > $S/installed; echo com.dofun.variety/com.dofun.overseasvariety.Launcher > $S/home; printf 1 > $S/prop/persist.tw.ipheth; printf 1 > $S/prop/persist.sys.zlink.cp.wired.disa; echo 'immersive.navigation=*' > $S/policy; fi
(cd $S; eval "$3")
python3 /home/claude/win/sim/helper.py "$K" > /tmp/helper.log 2>&1 & H=$!; /usr/bin/sleep .7
[ -n "$NOADB" ] || cp /home/claude/win/sim/adb.exe /home/claude/win/p2/drive_c/windows/adb.exe
[ -n "$NOADB" ] && [ -e /home/claude/win/p2/drive_c/windows/adb.exe ] && mv /home/claude/win/p2/drive_c/windows/adb.exe /tmp/adb.exe.away
cd "$K"; printf "$2" | sed 's/$/\r/' > /tmp/ans.txt; feed() { while IFS= read -r l; do /usr/bin/sleep ${GAP:-4}; printf '%s\n' "$l"; done < /tmp/ans.txt; /usr/bin/sleep 1; }
echo "################ $1"; env -i HOME=/root PATH=/usr/bin:/bin USER=root WINEARCH=win64 WINEDEBUG=-all WINEPREFIX=/home/claude/win/p2 timeout 150 /usr/lib/wine/wine64 cmd /c STEREO.bat < <(feed) 2>/dev/null | tr -d '\r' | head -c 6000; kill $H 2>/dev/null; cat /tmp/helper.log | grep -v '^up'
