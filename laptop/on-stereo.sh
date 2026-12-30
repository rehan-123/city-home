#!/system/bin/sh
# Runs on the stereo, started by STEREO.bat. No root, nothing is uninstalled, no firmware, MCU, CAN or camera setting is touched.
#   go     clean up, free the USB port, make City Home the home screen     undo   put all of that back     check  only reads
PKG=com.rehan.cityhome; LINK=com.zjinnova.zlink; FACTORY=com.dofun.variety/com.dofun.overseasvariety.Launcher
D=${DATA:-/sdcard/Android/data/$PKG/files}; T=${KEEP:-/data/local/tmp}; LIST=$T/cityhome-off.txt; W=${PAUSE:-2}
SHORT="com.autolauncher.motorcar com.htetznaing.adbotg com.android.printspooler com.android.printservice.recommendation com.android.dreams.basic com.android.bookmarkprovider com.android.providers.partnerbookmarks com.tw.bug.report"
VITAL="com.android.systemui com.tw.service com.android.bluetooth com.tw.reverse $LINK com.tw.bt"
P1=persist.tw.ipheth; P2=persist.sys.zlink.cp.wired.disa; P3=persist.sys.speedplay.cp.wired.disa
row() { printf "  %-24s%s\n" "$1" "$2"; }
name() { case $1 in com.autolauncher.motorcar) echo "AutoLauncher";; com.htetznaing.adbotg) echo "ADB OTG";; com.android.printspooler) echo "Printing";; com.android.printservice.recommendation) echo "Printer suggestions";; com.android.dreams.basic) echo "Screen saver";; com.android.bookmarkprovider) echo "Old bookmarks";; com.android.providers.partnerbookmarks) echo "Preset bookmarks";; com.tw.bug.report) echo "Factory bug reporter";; *) echo "$1";; esac; }
here() { pm list packages "$1" | grep -qx "package:$1"; }
off() { pm list packages -d "$1" | grep -qx "package:$1"; }
up() { for v in $VITAL; do [ -n "$(pidof $v)" ] && echo $v; done; return 0; }
missing() { for v in $1; do [ -n "$(pidof $v)" ] || echo $v; done; }
shared() { [ "$(getprop $P1)" = 1 ] || [ "$(getprop $P2)" = 1 ]; }
free() { while read -r k v u; do [ "$k" = MemAvailable: ] && echo $((v/1024)); done < ${MEM:-/proc/meminfo}; }
home() { cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1; }
note() { mkdir -p $D 2>/dev/null; { echo "$1 $(date +%s)"; [ -s $LIST ] && while read -r p; do echo "off $p"; done < $LIST; } > $D/setup.txt; }
main() { case "$1" in
go) bad=0; m=$(free); echo "  Working, about a minute"; usb="already off"
  if shared; then usb="was on, now off"; setprop $P1 0; setprop $P3 0; setprop $P2 0; am broadcast -a $LINK.action.USB_IDLE -p $LINK >/dev/null 2>&1; fi
  case "$(settings get global policy_control)" in *immersive*) settings delete global policy_control >/dev/null; echo "  Cropped apps            fixed, they end above the knobs again";; esac
  for p in $SHORT; do here $p || continue
    if off $p; then row "$(name $p)" "already off"; continue; fi
    was="$(up)"; pm disable-user --user 0 $p >/dev/null 2>&1; off $p || { row "$(name $p)" "the stereo refused, left on"; continue; }
    sleep $W; if [ -n "$(missing "$was")" ]; then sleep $((W*3)); fi
    if [ -n "$(missing "$was")" ]; then pm enable $p >/dev/null 2>&1; row "$(name $p)" "the stereo needs it, back on"; continue; fi
    grep -qx "$p" $LIST 2>/dev/null || echo "$p" >> $LIST; row "$(name $p)" "off"; done
  pm grant $PKG android.permission.ACCESS_FINE_LOCATION; cmd notification allow_listener $PKG/$PKG.Ears >/dev/null
  note go; am start -n $PKG/.Home >/dev/null 2>&1; cmd package set-home-activity $PKG/.Home >/dev/null; sleep $((W*2))
  case "$(home)" in $PKG/*) echo "  Home screen             City Home";; *) echo "  Home screen             press Home and choose City Home"; bad=1;; esac
  [ -n "$(pidof $PKG)" ] || { echo "  City Home               NOT RUNNING"; bad=1; }
  if [ -f $D/setup.txt ] || shared; then sleep $((W*3)); fi
  if shared; then echo "  USB Network Sharing     STILL ON: switch it off in Settings, Network"; bad=1; else echo "  USB Network Sharing     $usb"; fi
  if [ -f $D/setup.txt ]; then echo "  TLink and Wi-Fi steps: on the stereo, tap Set everything up"; else echo "  TLink at every start    on (Wi-Fi goes off at each start to make room for it)"; fi
  echo "  Free memory             $m MB before, $(free) MB now"; [ $bad = 0 ] && echo "RESULT: OK" || echo "RESULT: LOOK ABOVE";;
undo) bad=0; if [ -s $LIST ]; then while read -r p <&3; do case " $SHORT " in *" $p "*) ;; *) continue;; esac; pm enable $p >/dev/null 2>&1; if off $p; then row "$(name $p)" "would not switch on"; bad=1; else row "$(name $p)" "on again"; fi; done 3< $LIST; else echo "  No apps were switched off from here"; fi
  note back; am start -n $PKG/.Home >/dev/null 2>&1; sleep $((W*2)); cmd package set-home-activity $FACTORY >/dev/null; am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null 2>&1
  [ $bad = 0 ] && rm -f $LIST; echo "  Home screen: $(home)"; echo "  USB Network Sharing stays off, as the factory ships it"; [ $bad = 0 ] && echo "RESULT: OK" || echo "RESULT: LOOK ABOVE";;
check) echo "City Home      $(dumpsys package $PKG | sed -n 's/.*versionName=//p' | head -1)"; echo "Home screen    $(home)"; shared && echo "USB sharing    ON, it blocks the cable" || echo "USB sharing    off"
  echo "TLink          $([ -n "$(pidof $LINK)" ] && echo running || echo "not running"), $(dumpsys package $LINK | sed -n 's/.*versionName=//p' | head -1)"; echo "Free memory    $(free) MB"; echo "Running        $(up | tr '\n' ' ')"
  echo "Switched off   $(pm list packages -d | sed 's/package://' | tr '\n' ' ')"; echo "Hotspot        $(dumpsys wifi 2>/dev/null | grep -iE 'mWifiApState|SoftApState' | head -1 | tr -s ' ')"
  echo "TLink settings:"; getprop | grep -iE 'zlink|\.zj\.|speedplay|ipheth|tw\.link'; echo "Phone on USB:"; dumpsys usb 2>/dev/null | grep -iE 'product_name|manufacturer_name|vendor_id|product_id' | head -12
  echo "Last starts and stops:"; tail -40 $D/power.log 2>/dev/null; echo "City Home crashes: $(logcat -b crash -d 2>/dev/null | grep -c $PKG)"; echo "RESULT: OK";;
*) echo "go, undo or check";; esac; }
main "$1" 2>&1 | tee $T/cityhome-report.txt
