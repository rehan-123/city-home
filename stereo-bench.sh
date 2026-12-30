#!/bin/bash
# Speed check for the Soundfire (A133) stereo. Takes about 2 minutes, with the car parked and CarPlay disconnected.
#   bash ~/stereo-backup/stereo-bench.sh before     run once before changing anything
#   bash ~/stereo-backup/stereo-bench.sh after      run again later, and it prints the difference
# It closes and reopens Settings, Maps and YouTube Music to time them, so music stops. No settings are changed.
BASE="$(cd "$(dirname "$0")" && pwd)"; D="$BASE/bench"; mkdir -p "$D"
ADB="$(command -v adb)" || { echo "STOPPED: adb not found"; exit 1; }
[ -n "$1" ] && [[ "$1" =~ ^[a-z0-9-]+$ ]] || { sed -n '2,5p' "$0" | sed 's/^# *//'; exit 0; }
if [ -z "$SERIAL" ]; then
  for s in $("$ADB" devices </dev/null | awk 'NR>1 && $2=="device"{print $1}'); do
    [ "$("$ADB" -s "$s" shell getprop ro.product.model </dev/null | tr -d '\r')" = "A133" ] && { SERIAL="$s"; break; }
  done
fi
[ -n "$SERIAL" ] || { echo "STOPPED: no A133 stereo connected. Run adbon in Termux on the stereo, then: adb connect IP:5555"; exit 1; }
sh_() { "$ADB" -s "$SERIAL" shell "$@" </dev/null 2>&1 | tr -d '\r'; }
F="$D/$1.txt"; : > "$F"; put() { printf '%s|%s\n' "$1" "$2" >> "$F"; printf '  %-34s %s\n' "$1" "$2"; }
mid() { sort -n | awk '{a[NR]=$1}END{if(NR)print a[int((NR+1)/2)];else print "n/a"}'; }
home() { sh_ am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null; sleep 3; }
P=com.rehan.cityhome; echo "Measuring '$1'"; home
put "Free memory, MB" "$(for i in 1 2 3; do sh_ cat /proc/meminfo | awk '/MemAvailable/{print int($2/1024)}'; sleep 2; done | mid)"
put "Running processes" "$(sh_ ps -A -o NAME | grep -c '\.')"
put "Processor load, 1 minute" "$(sh_ cat /proc/loadavg | awk '{print $1}')"
put "Last start-up to screen, s" "$(sh_ logcat -b events -d | sed -n 's/.*boot_progress_enable_screen: *\([0-9]*\).*/\1/p' | tail -1 | awk '{printf "%.0f",$1/1000}END{if(!NR)printf "not in the log"}')"
put "City Home memory, MB" "$(sh_ dumpsys meminfo -s $P | awk '/TOTAL/{for(i=1;i<=NF;i++)if($i~/^[0-9]+$/){print int($i/1024);exit}}')"
sh_ dumpsys gfxinfo $P reset >/dev/null; echo "  Watch the home screen for 15 seconds"; sleep 15
G="$(sh_ dumpsys gfxinfo $P)"; put "City Home frames drawn" "$(sed -n 's/.*Total frames rendered: *//p' <<< "$G" | head -1)"
put "City Home late frames" "$(sed -n 's/.*Janky frames: *//p' <<< "$G" | head -1)"; put "City Home slowest 10%, ms" "$(sed -n 's/.*90th percentile: *\([0-9]*\)ms.*/\1/p' <<< "$G" | head -1)"
for q in "Settings|com.android.settings" "Maps|com.google.android.apps.maps" "YouTube Music|com.google.android.apps.youtube.music"; do n=${q%%|*}; p=${q#*|}
  a="$(sh_ cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER "$p" | tail -1)"; case "$a" in */*) ;; *) put "$n opens in, ms" "n/a"; continue;; esac
  put "$n opens in, ms" "$(for i in 1 2 3; do sh_ am force-stop "$p" >/dev/null; sleep 2; sh_ am start -W -n "$a" | sed -n 's/^TotalTime: *//p'; sleep 2; done | mid)"; home; done
sh_ settings list global > "$D/$1-settings.txt"; sh_ pm list packages -d > "$D/$1-off.txt"
if [ "$1" != before ] && [ -s "$D/before.txt" ]; then echo; printf '%-34s %14s %14s\n' "" before "$1"; paste -d'|' "$D/before.txt" "$F" | awk -F'|' '{printf "%-34s %14s %14s\n",$1,$2,$4}' | tee "$D/compare-$1.txt"; fi
echo; echo "DONE: saved in $D"
