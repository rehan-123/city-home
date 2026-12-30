<p align="center">
  <a href="#the-film"><img src="media/preview.webp" width="100%" alt="City Home running: the start-up film, the parked screen with the car on a 3D map, and the driving screen with speed, street names and music"></a>
</p>

# City Home

A home screen for Android car stereos, built to feel like it came with the car. It starts with a film of your own car, puts it on a live 3D map of the streets around you, and keeps every control big enough to use while driving.

It's written in plain Java with no libraries, and made for a stereo with 2 GB of RAM. It needs no root, and it never touches the firmware, CAN bus or cameras.

**[Watch the full film](#the-film)** or **[download the app](https://github.com/rehan-123/city-home/releases)**

<table>
  <tr>
    <td width="50%"><img src="media/parked.webp" alt="Parked screen: a burgundy car on a 3D map, with the time, weather, trip and music"><br><b>Parked.</b> Your car stands on the map where you left it, with the weather, your trip and your music.</td>
    <td width="50%"><img src="media/driving.webp" alt="Driving screen: speed dial, road name and the next turn over a 3D map"><br><b>Driving.</b> Speed, road name and the next Google Maps turn. The brake lights glow when you slow down.</td>
  </tr>
</table>

## The film

54 seconds: start-up, parked, a drive with the live map, and the goodbye.

https://github.com/user-attachments/assets/eed71f98-716c-4ba2-905a-c0da73f19b16

It was recorded on a computer from the app's own drawing code, with a sample map of Zürich and sample songs. There's a [sharper 23 MB copy](media/city-home-walkthrough.mp4) to download.

## What it does

- **Three looks.** Car, with the map and the moving car. Middle, with a still car and a line of light that fills with your speed. Light line, the simplest one. Switch in Control Centre > Display > Look.
- **Four backgrounds** besides plain black, including one lit in the colours of the album you're playing.
- **Music, maps, radio, phone and sound** one tap away, plus a ten-band equaliser.
- **A Control Centre** for brightness, connections, sound, notifications and set-up.
- **Safe while moving.** Above about 6 km/h, settings and search lock until you stop.
- **Steps aside for the reverse camera.** The film and map stop the moment any camera opens.
- **Everything can be undone,** from the stereo or from a computer.

<img src="media/city-home-backgrounds.png" width="100%" alt="The four backgrounds, parked and driving: Blue hour, Showroom, City lights and Song colour">

## Will it work on my stereo?

It's made for one unit: a Soundfire stereo with an Allwinner A133 chip, Android 10, 2 GB of RAM and a 1280 x 720 screen. **Version 5.5.1 passes its tests on a computer but hasn't been confirmed in the car yet**, and no version has been tried on another stereo. The app itself needs Android 8 or later. The Windows installer stops if it finds a different chip, and the set-up steps are written for that factory software.

A 2 GB unit can struggle with the live map and moving car, so version 5.5.1 starts in the lighter Middle look. The film above shows the Car look.

## Install

Park first. After installing, check the radio, a Bluetooth call and the reverse camera before you drive.

| From | How |
|---|---|
| A pen drive | Copy `CityHome-5.5.1-public.apk` from the [latest release](https://github.com/rehan-123/city-home/releases), open it on the stereo, then tap **Set everything up** |
| A Windows laptop | Extract `stereo-setup-public.zip` from the same release and open `STEREO.bat`. No admin rights needed |
| A Mac | Use [`city-home.sh`](city-home.sh) |

The [guide](docs/guide.md) covers every step, how to undo it, permissions and what to do if something goes wrong.

## Build it, and use your own car

```
KEYPASS=your-own-password bash build.sh
```

That needs Linux with JDK 21 and the Android build tools; the [guide](docs/guide.md#building-it) has the details. The car pictures are in `car/` and the film is `assets/reel.bin`.

| Folder | What's inside |
|---|---|
| `src` | The app: 30 Java files, about 2,100 dense lines |
| `car`, `walls`, `icons`, `assets` | Pictures, backgrounds, icon set, film and fonts |
| `artwork` | The scripts that made the car, film and icons |
| `test`, `test-benches` | Tests, with a simulated stereo, ADB and map |
| `laptop` | The Windows installer |

## Privacy

No account, no ads, no tracking. Weather comes from Open-Meteo, with your position rounded to about 10 km. Map squares come from OpenFreeMap.

## Credits

Map data © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, served by [OpenFreeMap](https://openfreemap.org) in the [OpenMapTiles](https://openmaptiles.org) format. Weather by [Open-Meteo](https://open-meteo.com). The typeface is [Saira](https://github.com/Omnibus-Type/Saira), under the [SIL Open Font License](font/package/LICENSE).

This is a personal project and isn't affiliated with Honda. The car in the pictures is mine, with its number plate blanked.
