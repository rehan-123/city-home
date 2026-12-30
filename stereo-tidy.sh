#!/bin/bash
# Reversible clean-up for the Soundfire (A133) stereo. Park the car first.
#   bash ~/stereo-backup/stereo-tidy.sh list     show what could be switched off (changes nothing)
#   bash ~/stereo-backup/stereo-tidy.sh 1        go through group 1, one y/n per app
#   bash ~/stereo-backup/stereo-tidy.sh 2        group 2, same way (3 and 4 too)
#   bash ~/stereo-backup/stereo-tidy.sh undo     switch everything back on
#   bash ~/stereo-backup/stereo-tidy.sh undo com.example.app     just one app
# Apps are disabled, never deleted. A factory reset also brings them back.
BASE="$(cd "$(dirname "$0")" && pwd)"; LOG="$BASE/tidy-log.txt"; OFF="$BASE/tidy-off.txt"
ADB="$(command -v adb)" || { echo "STOPPED: adb not found"; exit 1; }
if [ -z "$SERIAL" ]; then
  for s in $("$ADB" devices </dev/null | awk 'NR>1 && $2=="device"{print $1}'); do
    [ "$("$ADB" -s "$s" shell getprop ro.product.model </dev/null | tr -d '\r')" = "A133" ] && { SERIAL="$s"; break; }
  done
fi
[ -n "$SERIAL" ] || { echo "STOPPED: no A133 stereo connected. Run adbon in Termux on the stereo, then: adb connect IP:5555"; exit 1; }
sh_() { "$ADB" -s "$SERIAL" shell "$@" </dev/null 2>&1 | tr -d '\r'; }
# group|package|what it is, and what you lose
LIST='1|com.autolauncher.motorcar|AutoLauncher, your other car launcher|Its home screen and widgets
1|com.android.printspooler|Printing|You could not print from the stereo
1|com.android.printservice.recommendation|Printer suggestions|Nothing useful in a car
1|com.android.dreams.basic|Screen saver|No screen saver
1|com.android.bookmarkprovider|Old browser bookmarks|Nothing visible
1|com.android.providers.partnerbookmarks|Preset browser bookmarks|Nothing visible
1|com.tw.bug.report|Factory bug reporter|The factory tool for sending logs
2|com.dofun.dofunweather.main|Factory weather|Weather on the factory home screen stops
2|com.android.nfc|NFC|Tapping cards or tags, if the stereo even has the hardware
2|com.android.apps.tag|NFC tag reader|Goes with NFC
3|com.huawei.hisight|Huawei HiCar, screen part|HiCar from a Huawei phone stops. CarPlay and Android Auto use Zlink
3|com.huawei.nearby|Huawei HiCar, discovery|Same as above
3|com.huawei.dmsdpdevice|Huawei HiCar, device link|Same as above
4|com.abupdate.fota_demo_iot|Factory firmware updater|No update prompts. Switch it back on before updating
4|com.ab2update.fota_demo_iot|Factory app updater|Same as above'
# If any of these stops after a change, that change is reversed at once.
VITAL="com.android.systemui com.tw.service com.android.bluetooth"
state() { if sh_ pm list packages -d | grep -qx "package:$1"; then echo off; elif sh_ pm list packages | grep -qx "package:$1"; then echo on; else echo missing; fi; }
mem() { sh_ dumpsys meminfo -s "$1" | awk '/TOTAL/{for(i=1;i<=NF;i++)if($i~/^[0-9]+$/){printf "%d MB",$i/1024;exit}}'; }
alive() { for v in $VITAL; do [ -n "$(sh_ pidof "$v")" ] && echo "$v"; done; }
note() { echo "$(date '+%Y-%m-%d %H:%M:%S') $*" >> "$LOG"; }
free() { sh_ cat /proc/meminfo | awk '/MemAvailable/{print int($2/1024)}'; }
on() { sh_ pm enable "$1" >/dev/null; [ "$(state "$1")" = on ]; }

case "$1" in
  list) g=""; while IFS='|' read -r n p a b; do
      [ "$n" = "$g" ] || { g=$n; case $n in 1) echo; echo "GROUP 1  Not used in a car";; 2) echo; echo "GROUP 2  Fine to switch off if you don't use them";; 3) echo; echo "GROUP 3  Huawei phones only";; 4) echo; echo "GROUP 4  Updaters. Leave on if you still want factory updates";; esac; }
      printf '  %-42s %-8s %-7s %s\n' "$p" "$(state "$p")" "$(mem "$p")" "$a"; done <<< "$LIST"
    echo; echo "Free memory now: $(free) MB. Nothing was changed.";;
  1|2|3|4) before="$(alive)"; m0=$(free); n=0; echo "Free memory now: $m0 MB"; note "group $1 started, free $m0 MB"
    while IFS='|' read -r g p a b <&3; do [ "$g" = "$1" ] || continue
      [ "$(state "$p")" = on ] || { echo; echo "$p: already off, or not here"; continue; }
      printf '\n%s  (%s)\n  You lose: %s\n  Switch it off? (y/N) ' "$a" "$p" "$b"; read -r y; [ "$y" = y ] || [ "$y" = Y ] || { echo "  Left on"; continue; }
      sh_ pm disable-user --user 0 "$p" >/dev/null; sleep 2
      [ "$(state "$p")" = off ] || { echo "  The stereo refused. Nothing changed."; note "refused $p"; continue; }
      if [ "$(alive)" != "$before" ]; then sleep 4; fi
      if [ "$(alive)" != "$before" ]; then on "$p" && echo "  Something important stopped, so it is back on." || echo "  PROBLEM: run this now: adb shell pm enable $p"; note "reversed $p"; continue; fi
      echo "$p" >> "$OFF"; note "off $p"; n=$((n+1)); echo "  Off"
    done 3<<< "$LIST"
    m1=$(free); note "group $1 finished, $n switched off, free $m1 MB"
    echo; echo "DONE: $n switched off. Free memory $m0 MB before, $m1 MB now."
    [ $n -gt 0 ] && echo "Now check: radio, Bluetooth call, CarPlay, reverse camera, steering buttons. Anything wrong: bash \"$0\" undo";;
  undo) [ -s "$OFF" ] || { echo "Nothing to undo."; exit 0; }; bad=0; keep=""
    while read -r p <&3; do if [ -n "$2" ] && [ "$2" != "$p" ]; then keep="$keep$p
"; continue; fi
      if on "$p"; then echo "On again: $p"; note "on $p"; else echo "FAILED: $p"; bad=1; keep="$keep$p
"; fi; done 3< <(sort -u "$OFF"); printf '%s' "$keep" > "$OFF"
    [ $bad = 0 ] && echo "DONE. Restart the stereo to finish." || echo "Some failed. Tell Claude.";;
  *) sed -n '2,8p' "$0" | sed 's/^# *//';;
esac
