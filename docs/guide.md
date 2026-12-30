# City Home guide

How to install, use, undo and build City Home 5.5.1 on the stereo it was made for: a Soundfire unit with an Allwinner A133, Android 10 and a 1280 x 720 screen. Everything here is reversible. No firmware, system partition, MCU or CAN setting is changed.

## Install without a computer

1. Download `CityHome-5.5.1-public.apk` from the [latest release](https://github.com/rehan-123/city-home/releases) to a pen drive, plug it into the stereo and open it in the file manager. Install over the old version, don't uninstall first.
2. Open City Home. The set-up page comes up by itself. Tap **Set everything up**, and tap **Allow** (tick Always allow) if the stereo asks about USB debugging.
3. Restart the stereo once.

What that one tap does, and how to undo it (Control Centre > Set-up):

| Step | Change | Undo |
|---|---|---|
| USB port | Turns the factory's USB Network Sharing off, exactly as its own switch does, and checks it at every start | The switch on the page |
| TLink | Sends it the factory's own wake-up signal when the car starts, then opens it | The switch, and Open when the car starts |
| Wi-Fi | Off when the car starts, so TLink can use it for its hotspot. Turning it on by hand is respected until the next start | The switch |
| Apps | Switches off AutoLauncher, ADB OTG, printing, the screen saver, old bookmarks and the factory bug reporter. Nothing is uninstalled | Each app's own switch, or Put it all back |
| Home | Makes City Home the home screen | Control Centre > Advanced > Open the factory home screen, or `city-home.sh undo` |

If the ADB port was closed, City Home opens it for this job and closes it again. After each app it checks that the screens, factory service, Bluetooth, reverse camera and TLink are still running, and puts the app back if one has stopped.

## Install from a Windows laptop

Download `stereo-setup-public.zip` from the [latest release](https://github.com/rehan-123/city-home/releases), extract it and open `STEREO.bat`. It needs no admin rights. It gets ADB from Google if the laptop has none, connects to the stereo's address, saves the installed version in `old`, installs City Home, does the set-up above and offers to restart the stereo. Menu 2 only reads and saves a report. Menu 3 undoes it.

## Install from the Mac

Do this parked. For a long session, keep the engine running outdoors so the battery doesn't drain.

Save the app from the latest release next to `city-home.sh`, named `CityHome.apk`.

1. On the stereo, open its ADB port. On this unit, `adbon` (a small Termux script) does that.
2. On the Mac, on the same hotspot. The script finds the stereo by itself, so you don't need its IP address:

```
bash city-home.sh try
```

3. Look around. If it's good, make it the home screen: `bash city-home.sh keep`
4. Optional: `bash city-home.sh allow` unlocks brightness, do not disturb and dock hiding. It asks about each one.
5. Optional clean-up, one group at a time: `bash stereo-tidy.sh list`, then `1`, `2`, `3` or `4`.
6. To measure a clean-up, run `bash stereo-bench.sh before` ahead of it and `bash stereo-bench.sh after` once it's done

After every step, check the radio, a Bluetooth call, CarPlay, the reverse camera, the knobs and the steering buttons.

## If something goes wrong

| Problem | What to do |
|---|---|
| The moving car stutters or looks wrong | Control Centre > Automation > Moving car, off. The home screen then uses still pictures of the same car |
| The reverse camera sticks | Don't rely on it: use the mirrors. Run `city-home.sh check` right after it happens. To rule City Home out, use `city-home.sh undo` and reverse a few times with the factory home screen |
| TLink doesn't connect by itself | Turn the phone's hotspot **off**, and its Wi-Fi and Bluetooth on, then open TLink. Wireless Android Auto needs the phone to join the stereo's own Wi-Fi |
| The map is missing | It needs a GPS fix once, and internet for streets it hasn't seen. Control Centre > Advanced > Save a diagnostics report says what the map is doing |
| The map stutters | It lowers its own quality by itself within a few seconds. If that isn't enough: Control Centre > Automation > Live map wallpaper, off |
| You want an earlier version back | `city-home.sh old` for 4.1, or `old 4.0`, `old 3.3`, `old 2.0` (the newer version has to be uninstalled first, so its settings are lost) |
| You want the factory home screen | `city-home.sh undo`, or on the stereo: Control Centre > Advanced > Open the factory home screen |
| City Home crashes | After two crashes in a minute it opens the factory home screen by itself |
| An app or feature stopped after the clean-up | `stereo-tidy.sh undo`, then restart |
| The dock is hidden and you need it | Swipe up from the bottom edge |
| No Mac nearby | Settings > Apps > City Home > Uninstall |
| The sound is odd | Sound > switch off. The equaliser stops at once |


## Using it

- **Hold a dock button** to choose which app it opens. **Hold an app** for favourites and app info.
- **Hold Home or Work** in Maps to save the place where you are.
- **Tap the car** while parked for the dive into the grille. Tap again to come back. **Hold the car** for a demo of the driving view. **Hold the trip numbers** to reset them.
- **Tap the map** while driving to change the zoom: normal, wide, close.
- **Google Maps turns on the home screen:** Control Centre > Notifications. Off until you switch it on. Start directions in Google Maps, then come back to City Home.
- **Swipe left** for apps. **Swipe right** to go back.
- Above about 6 km/h the driving view takes over, and Control Centre and search lock until you've stopped.

## Permissions

| Permission | Why | When |
|---|---|---|
| Location | Speed, trip, weather and place name | `try` |
| Notification access | Reads the current song. If you switch on Google Maps turns, it also reads that one notification from Google Maps, and nothing else | `try` |
| Internet | Weather from Open-Meteo, with your position rounded to about 10 km. Map squares from OpenFreeMap, which can see which squares, about 2 km across, are asked for. No account, no name | Install |
| Modify system settings | Brightness only | `allow`, asked |
| Do not disturb access | The do not disturb switch | `allow`, asked |
| Write secure settings | Dock hiding, status bar icons, animation speed | `allow`, asked |

`city-home.sh lock` takes the last three away and puts the original settings back.

## The live map

- Streets, buildings, names, petrol pumps, metro stations and hospitals come from OpenStreetMap, through OpenFreeMap. It's free and has no usage limit.
- A square of map is about 2 km across. In the sample map used for testing they averaged about 40 KB, and up to 400 KB in a city centre. Each one is kept on the stereo (up to about 220 MB), so roads you've driven need no internet.
- It shows where you are. It doesn't plan routes, and it can't show traffic or speed limits. Google Maps still does that.
- Building heights are only as good as OpenStreetMap: where nobody has entered a height, the building is drawn low.
- While parked the map circles slowly for a minute and a half, then rests.

## Building it

Run `build.sh` on Linux with JDK 21, aapt, dalvik-exchange, zipalign, apksigner and the android-23 `android.jar`:

```
KEYPASS=your-own-password bash build.sh
```

The first build creates `key.jks`, your own signing key. Keep it and never commit it: Android only accepts updates signed with the same key. That also means your build can't install over the released app. Uninstall one before you install the other.

The scripts that made the car, film and icons are in `artwork/`, and the simulated stereo, ADB and map tests are in `test/` and `test-benches/`. Many of them point to folders under `/home/claude/`, where they were first run, so change those paths before you use them. The original photos and film clips aren't in the repo.

## Changes

**5.1** (28 December 2026)
- When any camera opens, City Home now stops the film and the map at once and hands the video hardware back, then carries on 1.5 seconds after the camera closes. Earlier versions kept both running behind the reverse picture: the factory shows that picture in a window that Android doesn't report to the screen below
- `city-home.sh check` saves a read-only report about the camera, TLink and memory

**5.0** (28 December 2026)
- New driving page. A live 3D map of the streets around you is the wallpaper, with your own burgundy City on it, seen from behind. It turns with you, its brake lights work, and it leaves a trail of the way you came
- New parked page. Your car from the film stands in front of the map of where it's parked
- Album covers are about three times bigger and melt into the map. The cover's colour tints the horizon. When nothing plays, the last cover stays
- Speed dial, the name of the road you're on, and optionally the next Google Maps turn
- CarPlay moved into the dock. The Maps page has the map behind it
- `city-home.sh` finds the stereo on the hotspot by itself

**4.1** (28 December 2026)
- Much sharper picture. Every frame of your two clips was rebuilt at twice the size by an AI upscaler, thin bright lines no longer have stair-steps, and dark areas no longer break into bands
- Nearly twice the picture data in the film. The player reads it straight from the app file, so it doesn't use more memory
- Less red. The paint is a real burgundy, front and back now match, and the badge and trim are silver. Bright red is left to the tail lamps
- New standard theme, Nightfall: silver icons with the cool blue from the car's own reflections. The red theme is still there as Sport, under Control Centre > Display

**4.0** (28 December 2026)
- The car is now moving film instead of a picture. The front, the start-up film and the goodbye come from your own Power On and Power Off clips. The driving view is your rear photo, graded to match them
- Parked: the camera drifts slowly round the front while light runs along the paint. Tap the car and it dives into the grille, lights the badge and comes back
- Setting off: the tail lamp wakes in the dark, then light opens up the car from behind. The alloys turn with your speed and the lamps brighten when you slow down
- Goodbye: your Power Off film, shortened to about 3 seconds because the stereo may cut the power within 2
- The film uses the stereo's video decoder only while the home screen is in front, and hands it back for CarPlay and video apps. (It did not do so for the reverse camera until 5.1)
- If the stereo can't play it, still pictures of the same car take over by themselves

**3.3** (28 December 2026)
- No underglow and no coloured light on the car, in any theme. It keeps its natural maroon, with soft white light and a quiet studio floor
- The theme colour stays in the icons, progress bars and switches
- Softer reflections while driving, and a new start-up film to match

**3.2** (28 December 2026)
- New start-up film in three shots: your grille, the lettering and tail lamp on your boot, then a pull-back from the headlamp. The badge and lettering are the real ones in your photos
- Your photos were enlarged and cleaned by an AI model, and small paint marks were retouched
- A new icon set: 3D metal, each with one lit part that takes the theme's colour
- Other apps' logos are turned to metal on the stereo itself. Control Centre > Display > City icons switches back to their own colours
- A brushed metal play button that lights up while music plays

**3.1** (28 December 2026)
- Your own City on the home screen, in the driving view and in the start-up film, cut out of your photos
- Your underglow is a separate light, so it takes each theme's colour
- While driving: wheels blur, street lamps pass, and their reflections slide along the paint at your real speed

**3.0** (28 December 2026)
- New design, with three themes: Sport, Midnight and Touring
- A driving view with the car seen from behind. The brake lights follow GPS slowing, not the brake pedal
- Start-up film and goodbye animation
- Full screens for music, maps, phone, sound and apps
- Ten-band equaliser with level, balance, four presets and two of your own
- Control Centre with seven sections
- App search, categories and favourites
- Ignition and sleep diary, to learn how this stereo really powers down

**2.0** Live speed, trip, weather and driving animation
**1.1** Dock moved clear of the knobs
**1.0** First version

## 5.1, the light version (28 December 2026)
- The live map and the looping car film are off. Both can be switched on again in Control Centre > Automation.
- The speed jumps to each GPS reading instead of gliding to it. Control Centre > Display > Speed correction adjusts it by a percentage.
- Apps get the factory dock back, so they end above the knobs. The switch that hid it is gone.
- Maps and Music in the dock open the app straight away.
- Control Centre > Android Auto shows whether the stereo sees the phone on the cable and whether TLink starts Android Auto on it.
- Not yet tried on the stereo. To go back: `city-home.sh old 5.0.1` (the script saves it first).

## 5.2, the first look is back (28 December 2026)
- The home screen is the light line again, from the first version: ice blue, with the four colour dots. It includes everything from 5.1.
- The car, speed dial and map aren't loaded in this look. To get the car back: Control Centre > Display > Look.
- The start-up film stays. Control Centre > Automation switches it off.
- Not yet tried on the stereo.

## 5.3, the look in between (28 December 2026)
- Three looks now: Light line, Middle and Car. Control Centre > Display > Look switches between them. 5.3 starts in Middle.
- Middle: one still picture of the car in front of the light line, bigger album art, and the seven-button dock. While driving, the line fills with the speed (full at 140 km/h) and moves for well under a second after each GPS reading. Nothing loops.
- The number plate in the Middle look's pictures is blank.
- Not yet tried on the stereo.

## 5.4, backgrounds (28 December 2026)
- Control Centre > Display > Background: Black, Showroom, City lights, Blue hour, Song colour. 5.4 starts on Blue hour. They work in the Light line and Middle looks.
- Each is one still picture, and only the chosen one is in memory. Song colour is the showroom lit in the colours of the album cover.
- The car has a new cut-out with ground shadows and tinted glass.
- Speed correction for the Middle look moved to Automation.
- Not yet tried on the stereo.

## 5.5, one-tap set-up (28 December 2026)
- Control Centre > Set-up does the whole set-up on the stereo itself, and can put it all back.

## 5.5.1, set-up from a laptop (29 December 2026)
- The Windows installer can finish the set-up with no taps on the stereo.
