#!/bin/bash
# City Home 5.5.1 for the Soundfire (A133) stereo. Park the car first.
# It finds the stereo by itself: run adbon in Termux on the stereo first, and join the same Wi-Fi.
#   bash ~/stereo-backup/city-home.sh try       install it and open it once
#   bash ~/stereo-backup/city-home.sh keep      make it the home screen
#   bash ~/stereo-backup/city-home.sh allow     unlock Control Centre switches, one y/n at a time
#   bash ~/stereo-backup/city-home.sh lock      take those permissions away again
#   bash ~/stereo-backup/city-home.sh shot      save a screenshot, smoothness and ignition log for Claude
#   bash ~/stereo-backup/city-home.sh check     only reads: what the reverse camera, TLink and memory were doing
#   bash ~/stereo-backup/city-home.sh tlink     records what TLink does while you connect the phone (changes no settings)
#   bash ~/stereo-backup/city-home.sh bootfilm  copy the start-up film for the factory Boot Animation app
#   bash ~/stereo-backup/city-home.sh old       go back to version 4.1 (or: old 5.0.1, old 4.0, old 3.3, old 2.0)
#   bash ~/stereo-backup/city-home.sh undo      put the factory home screen back
#   bash ~/stereo-backup/city-home.sh remove    factory home back, and uninstall City Home
BASE="$(cd "$(dirname "$0")" && pwd)"
PKG=com.rehan.cityhome; ME=$PKG/.Home; EARS=$PKG/$PKG.Ears
FACTORY=com.dofun.variety/com.dofun.overseasvariety.Launcher
case "$1" in try|keep|allow|lock|shot|check|tlink|tlinkget|bootfilm|old|undo|remove) ;; *) sed -n '2,14p' "$0" | sed 's/^# *//'; exit 0;; esac
ADB="$(command -v adb)" || { echo "STOPPED: adb not found"; exit 1; }
is_stereo() { [ "$("$ADB" -s "$1" shell getprop ro.product.model </dev/null 2>/dev/null | tr -d '\r')" = "A133" ]; }
connected() { for s in $("$ADB" devices </dev/null 2>/dev/null | awk '$2=="device"{print $1}'); do is_stereo "$s" && { SERIAL="$s"; return 0; }; done; return 1; }
# Looks on the Mac's own Wi-Fi only, for a device with the ADB port open, and keeps it only if it is the A133.
search() {
  mac="$(ipconfig getifaddr en0 2>/dev/null)"; net="${mac%.*}"
  [ -n "$mac" ] || { echo "STOPPED: the Mac isn't on Wi-Fi. Join the same hotspot as the stereo."; exit 1; }
  echo "Looking for the stereo on this Wi-Fi ($net.x)..."
  for round in 1 2; do
    found="$(for i in $(seq 1 254); do (nc -z -G 2 -w 2 "$net.$i" 5555 >/dev/null 2>&1 && echo "$net.$i") & done; wait)"
    for a in $found; do
      [ "$a" = "$mac" ] && continue
      "$ADB" connect "$a:5555" </dev/null >/dev/null 2>&1; told=
      for t in $(seq 1 30); do
        st="$("$ADB" -s "$a:5555" get-state </dev/null 2>&1)"
        [ "$st" = device ] && break
        case "$st" in *unauthorized*|*authorizing*) [ -n "$told" ] || echo "Tap Allow on the stereo (tick Always allow)."; told=1;; *) [ "$t" -gt 5 ] && break;; esac
        sleep 1
      done
      is_stereo "$a:5555" && { SERIAL="$a:5555"; echo "Found it at $a"; return 0; }
      "$ADB" disconnect "$a:5555" </dev/null >/dev/null 2>&1
    done
  done
  echo "STOPPED: no stereo found on $net.x. On the stereo, run adbon in Termux until it says OPEN, and check it is on the same hotspot as this Mac."; exit 1; }
[ -n "$SERIAL" ] || connected || search
sh_() { "$ADB" -s "$SERIAL" shell "$@" </dev/null 2>&1 | tr -d '\r'; }
home_now() { sh_ cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1; }
go_home() { sh_ am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null; }
set_home() { sh_ cmd package set-home-activity "$1"; go_home; sleep 2; echo "Home screen is now: $(home_now)"; }
shot() { mkdir -p "$BASE/shots"; f="$BASE/shots/$1-$(date +%H%M%S).png"; "$ADB" -s "$SERIAL" exec-out screencap -p </dev/null > "$f"; echo "Screenshot: $f"; }
version() { sh_ dumpsys package $PKG | sed -n 's/.*versionName=//p' | head -1; }
ask() { printf '\n%s\n  %s\n  Yes? (y/N) ' "$1" "$2"; read -r a; [ "$a" = y ] || [ "$a" = Y ]; }
granted() { sh_ dumpsys package $PKG | grep -q "$1: granted=true"; }
ORIG="$BASE/stereo-originals.txt"
KEYS="global policy_control
global window_animation_scale
global transition_animation_scale
global animator_duration_scale
secure icon_blacklist
system screen_brightness"
save_orig() { [ -s "$ORIG" ] || while read -r ns k <&3; do echo "$ns $k $(sh_ settings get "$ns" "$k")"; done 3<<< "$KEYS" > "$ORIG"; }
put_back() { [ -s "$ORIG" ] || return 0
  while read -r ns k v <&3; do case "$k $v" in policy_control*immersive*) v=;; esac; if [ -z "$v" ] || [ "$v" = null ]; then sh_ settings delete "$ns" "$k" >/dev/null; else sh_ settings put "$ns" "$k" "$v"; fi; done 3< "$ORIG"
  echo "Dock, status bar, animation speed and brightness are back to what they were."; }
# Apps must end above the knobs, so the factory dock stays visible in them. City Home hides it only on its own screen.
dock_back() { case "$(sh_ settings get global policy_control)" in *immersive*) sh_ settings delete global policy_control >/dev/null; echo "The factory dock is back in apps, so they end above the knobs again.";; esac; }
# Keeps a copy of the version that is on the stereo before it is replaced.
save_old() { v="$(version)"; case "$v" in [0-9]*) ;; *) return 0;; esac; [ -s "$BASE/old/CityHome-$v.apk" ] && return 0
  p="$(sh_ pm path $PKG | sed -n 's/^package://p' | head -1)"; mkdir -p "$BASE/old"
  [ -n "$p" ] && "$ADB" -s "$SERIAL" pull "$p" "$BASE/old/CityHome-$v.apk" </dev/null >/dev/null 2>&1; [ -s "$BASE/old/CityHome-$v.apk" ] && echo "Version $v is saved in old/."; return 0; }
install_() {
  "$ADB" -s "$SERIAL" install -r $2 "$1" </dev/null 2>&1 | tail -2
  [ -n "$(sh_ pm path $PKG)" ] || { echo "STOPPED: it didn't install."; exit 1; }
  sh_ cmd notification allow_listener "$EARS" >/dev/null
  sh_ pm grant $PKG android.permission.ACCESS_FINE_LOCATION >/dev/null   # speed and trip come from GPS
  sh_ logcat -b crash -c >/dev/null
  sh_ am start -n "$ME" | tail -1; sleep 9; shot try
  { sh_ logcat -b crash -d; sh_ dumpsys window windows | grep -iE 'mCurrentFocus|cityhome|NavigationBar|StatusBar' | head -20; } > "$BASE/shots/log.txt"
  if [ -n "$(sh_ pidof $PKG)" ] && ! grep -q "$PKG" <(sh_ logcat -b crash -d); then echo "DONE: version $(version) is open on the stereo."; echo "Home screen: $(home_now)"
  else echo "It crashed. Tell Claude, the log is saved. To go back: bash \"$0\" old"; exit 1; fi; }

# Hides Bluetooth/Wi-Fi addresses, long numbers, passwords and network names before anything is saved on the Mac.
clean() { perl -pe 's/([0-9a-f]{2}:){5}[0-9a-f]{2}/xx:xx/gi; s/\+?\d{10,}/<number>/g; s/((?:pass(?:word|phrase|wd)?|psk|presharedkey|pwd|\bkey)["\x27 ]*[:=]["\x27 ]*)[^ ,;}]+/$1<hidden>/gi; s/(ssid["\x27 ]*[:=] *)("[^"]*"|[^,;}]+)/$1<hidden>/gi'; }
fetch() { R=/data/local/tmp/tlink-rec; [ -n "$f" ] || f="$BASE/shots/tlink-$(date +%H%M%S).txt"
  [ "$(sh_ "[ -d $R ] && echo yes")" = yes ] || { echo "STOPPED: no recording on the stereo. Run: bash \"$0\" tlink"; exit 1; }
  sh_ touch $R/stop; sleep 4
  { echo "== looks"; sh_ cat $R/looks | uniq; echo "== log"
    sh_ "cat \$(ls -r $R/log*)" | grep -iE 'zlink|zjinnova|zbt|speedplay|usb|accessory|aoap|adbotg|SoftAp|hostapd|WifiAp|Tether|ConnectivityS|BluetoothA|tw\.bt.*(conn|hfp|spp|rfcomm)|TWService|cityhome|am_(kill|crash|anr|proc_start|proc_died|low_memory)|lowmemory|ANR in|FATAL|avc: denied' | tail -8000; } 2>&1 | clean >> "$f"
  sh_ rm -rf $R; echo; echo "Saved: $f"; echo "The recording is off the stereo. Tell Claude it's there."; }

case "$1" in
  try) save_old; dock_back; install_ "$BASE/CityHome.apk";;
  old) V="${2:-4.1}"; case "$V" in 2.0|3.3|4.0|4.1|5.0.1|5.1|5.2|5.3|5.4) ;; *) echo "STOPPED: choose 2.0, 3.3, 4.0, 4.1, 5.0.1, 5.1, 5.2, 5.3 or 5.4"; exit 1;; esac
    [ -s "$BASE/old/CityHome-$V.apk" ] || { echo "STOPPED: old/CityHome-$V.apk is missing"; exit 1; }
    ask "Go back to version $V" "Android needs the newer version uninstalled first, so its trip, favourites, saved map and sound settings are lost." || { echo "Nothing changed."; exit 0; }
    put_back; set_home "$FACTORY"; "$ADB" -s "$SERIAL" uninstall $PKG </dev/null
    install_ "$BASE/old/CityHome-$V.apk"; set_home "$ME";;
  keep) [ -n "$(sh_ pidof $PKG)" ] || { echo "STOPPED: run 'try' first."; exit 1; }
    set_home "$ME"; shot keep;;
  allow)
    [[ "$(version)" == [45].* ]] || { echo "STOPPED: run 'try' first (installed: $(version))"; exit 1; }
    save_orig; [ -s "$ORIG" ] || { echo "STOPPED: couldn't save the current settings"; exit 1; }
    ask "1 of 3: brightness" "Lets City Home change Android's screen brightness." && sh_ appops set $PKG WRITE_SETTINGS allow
    ask "2 of 3: do not disturb" "Lets City Home silence notifications." && sh_ cmd notification allow_dnd $PKG
    ask "3 of 3: tidy the status bar, change animation speed, bring the dock back" "Uses WRITE_SECURE_SETTINGS, a strong permission. City Home changes only those three things and remembers the old values." \
      && { sh_ pm grant $PKG android.permission.WRITE_SECURE_SETTINGS; granted android.permission.WRITE_SECURE_SETTINGS && echo "  Granted" || echo "  The stereo refused it"; }
    echo; echo "DONE. Open Control Centre on the stereo. Nothing has been changed yet.";;
  lock) put_back
    sh_ appops set $PKG WRITE_SETTINGS default; sh_ cmd notification disallow_dnd $PKG; sh_ pm revoke $PKG android.permission.WRITE_SECURE_SETTINGS
    granted android.permission.WRITE_SECURE_SETTINGS && echo "Still granted. Tell Claude." || echo "DONE: permissions removed";;
  bootfilm) [ -s "$BASE/CityFilm.ZIP" ] || { echo "STOPPED: CityFilm.ZIP is missing"; exit 1; }
    "$ADB" -s "$SERIAL" push "$BASE/CityFilm.ZIP" /sdcard/CityFilm.ZIP </dev/null 2>&1 | tail -1
    echo "Copied. Nothing has changed yet. This part is untested on your stereo."
    echo "To use it, on the stereo:"; echo "  1. Open the factory Boot Animation app and press Menu, or run this on the Mac: adb shell input keyevent 82"; echo "  2. Import from external storage: OK, then type Topway (capital T) and OK"; echo "  3. Pick CityFilm, wait ten seconds, then restart the stereo"
    echo "To go back: open the same app and pick one of the factory animations.";;
  undo) put_back; set_home "$FACTORY";;
  remove) put_back; set_home "$FACTORY"; "$ADB" -s "$SERIAL" uninstall $PKG </dev/null;;
  check) mkdir -p "$BASE/shots"; f="$BASE/shots/check-$(date +%H%M%S).txt"; echo "Reading only, about 20 seconds. Nothing on the stereo is changed."
    { echo "== $(date), City Home $(version), home $(home_now)"
      echo "== windows"; sh_ dumpsys window windows | grep -E 'mCurrentFocus|mFocusedApp|Window #|mHasSurface=true|isOnScreen=true' | head -60
      echo "== camera"; sh_ dumpsys media.camera | grep -vE 'metadata|android\.' | head -120
      echo "== busiest"; sh_ top -b -n 1 -m 15
      echo "== memory"; sh_ grep -E 'MemTotal|MemAvailable|SwapFree|CmaFree' /proc/meminfo; sh_ dumpsys meminfo | sed -n '/Total PSS by process/,/Total PSS by OOM/p' | head -30
      echo "== TLink"; sh_ pidof com.zjinnova.zlink; sh_ getprop | grep -iE 'zlink|phonelink|tw.link'; sh_ dumpsys activity services com.zjinnova.zlink | grep -E 'ServiceRecord|isForeground|startRequested'
      echo "== wi-fi"; sh_ dumpsys wifi | grep -iE '^Wi-Fi is|mWifiApState|SoftApState|CurState|mNetworkInfo|Frequency' | head -30; sh_ ip -4 addr | grep inet
      echo "== bluetooth"; sh_ dumpsys bluetooth_manager | grep -iE 'enabled|state:|ConnectionState|Bonded|Profile:' | head -30
      echo "== usb"; sh_ dumpsys usb | grep -E 'host_connected|connected=|current_mode|num_connects|manufacturer|product_name' | head -20
      echo "== City Home diary"; sh_ cat "/sdcard/Android/data/$PKG/files/power.log" | tail -60
      echo "== recent log"; sh_ logcat -d -v time -t 6000 | grep -iE 'ReverseView|ReverseActivity|RadarService|TWService|CameraService|CameraProvider|Camera3|zlink|zjinnova|SoftAp|hostapd|ANR in|lowmemorykiller|am_kill|am_anr|am_crash|FATAL|cityhome' | tail -500
    } 2>&1 | sed -E 's/([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}/xx:xx:xx:xx:xx:xx/g' > "$f"; echo "Saved: $f"; echo "Tell Claude it's there.";;
  tlink) mkdir -p "$BASE/shots"; f="$BASE/shots/tlink-$(date +%H%M%S).txt"; R=/data/local/tmp/tlink-rec
    { echo "== $(date), City Home $(version)"
      echo "== TLink app"; sh_ pidof com.zjinnova.zlink; sh_ dumpsys package com.zjinnova.zlink | grep -E 'versionName|firstInstallTime|lastUpdateTime|enabled=|stopped=|granted=false' | head -20; sh_ dumpsys activity services com.zjinnova.zlink | grep -E 'ServiceRecord|isForeground|startRequested'
      echo "== switches"; sh_ getprop | grep -iE 'zlink|\.zj\.|speedplay|tw\.link|ipheth|usb|adb|phone_connect'; for k in SYSTEM_USB1 DEFAULT_PHONE_CONNECT_APP; do echo "$k=$(sh_ settings get system $k)"; done; echo "adb_enabled=$(sh_ settings get global adb_enabled)"
      echo "== switched-off apps"; sh_ pm list packages -d
      echo "== apps that grab a phone on USB"; sh_ cmd package query-activities --brief -a android.hardware.usb.action.USB_DEVICE_ATTACHED | grep /
      echo "== bluetooth"; sh_ dumpsys bluetooth_manager | grep -iE '^ *enabled|^ *state:|ConnectionState' | head -20
      echo "== wi-fi"; sh_ dumpsys wifi | grep -iE '^Wi-Fi is|mWifiApState|SoftApState|curState|Frequency' | head -20
      echo "== usb before"; sh_ dumpsys usb | head -200; } 2>&1 | clean > "$f"
    # The recorder: Android's own log, plus a USB/Wi-Fi/TLink look every 3 seconds. Stops by itself after 12 minutes.
    rec="cd $R || exit; echo \$\$ > pid; logcat -b main,system,events,crash -v time -T 1 -f log -r 4096 -n 3 & L=\$!; e=\$((\$(date +%s)+720)); while [ \$(date +%s) -lt \$e ] && [ ! -e stop ]; do echo \"-- \$(date +%H:%M:%S) zlink=\$(pidof com.zjinnova.zlink) top=\$(dumpsys window windows | grep mCurrentFocus)\"; dumpsys usb | grep -iE 'vendor_id|product_id|manufacturer|product_name|num_connects|host_connected|handler|mode='; ip -4 addr | grep inet; ls /dev/bus/usb/*; sleep 3; done > looks 2>&1; kill \$L; echo ended >> looks"
    sh_ "rm -rf $R; mkdir $R" >/dev/null
    "$ADB" -s "$SERIAL" shell "cat > $R/run" <<< "$rec" >/dev/null 2>&1
    "$ADB" -s "$SERIAL" shell "setsid nohup sh $R/run >/dev/null 2>&1 </dev/null &" </dev/null >/dev/null 2>&1; sleep 4
    [ -n "$(sh_ cat $R/looks | head -1)" ] || { echo "STOPPED: the recorder didn't start. Tell Claude."; sh_ rm -rf $R; exit 1; }
    echo; echo "RECORDING on the stereo for 12 minutes. No setting is changed. Stay parked and do these now:"
    echo "  1. Cable:    unlock the phone, plug it into the stereo, open TLink, wait 30 seconds. Then unplug it."
    echo "  2. Wireless: hotspot OFF, Wi-Fi and Bluetooth ON, open TLink again, wait one minute."
    echo "  3. Hotspot ON again. Wait until the stereo and this Mac are both back on it."
    printf 'Then press Return here. '; read -r _
    "$ADB" disconnect "$SERIAL" </dev/null >/dev/null 2>&1; n=0; SERIAL=
    until connected; do n=$((n+1)); [ $n -gt 10 ] && { echo "STOPPED: can't reach the stereo. The recording is safe on it. When both are on the hotspot, run: bash \"$0\" tlinkget"; exit 1; }; (search) | grep -v STOPPED; sleep 3; done
    fetch;;
  tlinkget) fetch;;
  shot) shot now
    { echo "== version $(version), home $(home_now)"; echo "== frames"; sh_ dumpsys gfxinfo $PKG | grep -iE 'Total frames|Janky|percentile|Missed|Slow|Deadline' ; echo "== memory"; sh_ dumpsys meminfo -s $PKG | grep -E 'TOTAL|Graphics|Java Heap|Native Heap'; sh_ grep -E 'MemTotal|MemAvailable' /proc/meminfo
      echo "== services"; sh_ dumpsys activity services $PKG | grep -E 'ServiceRecord|isForeground'; echo "== sound effects"; sh_ dumpsys media.audio_flinger | grep -iE 'effect|session|AudioOut|Sample rate|Dynamics|Equalizer' | head -60
      echo "== power diary"; sh_ cat /sdcard/Android/data/$PKG/files/power.log | tail -80
      echo "== diagnostics"; sh_ cat /sdcard/Android/data/$PKG/files/diagnostics.txt | head -40
      echo "== crashes"; sh_ logcat -b crash -d | tail -40; } > "$BASE/shots/log.txt"; echo "Log: $BASE/shots/log.txt";;
esac
