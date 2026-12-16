# Senator Patches

Morphe patches by Senator.

## ❓ About

Patches that let Google Clock sync alarms between a phone and a Wear OS watch that is not a Pixel Watch.

### How to use these patches

Click the button below, or manually add this repo url to Morphe Manager: https://github.com/senatorhaa/morphe-patches

<a href="https://morphe.software/add-source?github=senatorhaa/morphe-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## Clock alarm sync

Google Clock only syncs alarms between a phone and a Pixel Watch. These patches make a copy of the phone Clock and of the Wear OS Clock, both with the package name `dev.senatorhaa.unclock`. The two copies sync alarms with each other, also with a watch that is not a Pixel Watch.

The approach is based on [liongalahad/pixel-watch-alarm-sync](https://github.com/liongalahad/pixel-watch-alarm-sync) (no code was copied; the patches are written against the Morphe API).

| Patch | App | What it does |
|---|---|---|
| Change package name | Phone and watch | Changes the package name to `dev.senatorhaa.unclock`, so on the phone the app installs next to the stock Clock. The app is named `Clock` on the phone and `Clock (Wear OS)` on the watch. Change the name with the App name option. |
| Allow non-Pixel watches | Watch | Lets the app install and start on any Wear OS watch, and turns on alarm sync there. |
| Fix online city search | Phone | Sends the stock Clock's package name and certificate to the Places API, so the world clock city search works in the renamed app. |
| Open-Meteo weather | Phone | Shows weather from Open-Meteo.com in the Clock tab and the world clock. The renamed app gets no weather from Google Weather. Adds a switch under Settings > Clock. |
| Remove telemetry | Phone and watch | Stops the app from recording usage events and Primes performance metrics, and from sending Clearcut logs to Google. |
| Add microG-RE support (off by default) | Phone | Makes the phone Clock use microG-RE instead of Google Play services, and spoofs the stock Clock's identity. The watch connection stays on Play services. Install microG-RE first. |

### microG-RE (optional, phone only)

**Add microG-RE support** is for a phone that uses microG-RE ([MorpheApp/MicroG-RE](https://github.com/MorpheApp/MicroG-RE) or ReVanced GmsCore) instead of Google Play services. It is off by default. Install microG-RE first.

- It sends microG-RE the stock Clock's package name and signing certificate (SHA-1 `38918a45...5788`), so Google sees the stock app.
- The watch connection keeps using Google Play services, because the watch is paired through it and microG-RE cannot see the watch. Alarm sync works with the patch on.
- Do not use it on the watch app.
- To check that it works, run `adb logcat -s SpoofUtils` on the phone. It logs that the package name and signature of `dev.senatorhaa.unclock` are spoofed.

You do not need microG-RE for the world clock city search. **Fix online city search** handles that on its own.

### Weather (Open-Meteo or OpenWeatherMap)

Google Weather only answers the stock Clock, so the renamed app shows no weather. **Open-Meteo weather** gets it from [Open-Meteo](https://open-meteo.com) instead and shows it in the same places: the local weather on the Clock tab and the weather of each city in the world clock.

- The source is Open-Meteo by default and needs no key. To use [OpenWeatherMap](https://openweathermap.org) instead, set the patch option **OpenWeatherMap API key** to a key from a free account (in the CLI: `-O openWeatherMapKey=YOUR_KEY`). The key goes into the patched app, so anyone with the APK can read it. New keys can take a couple of hours to start working.
- With a key, each place costs two requests (current weather and the 3-hour forecast, from which the high and low of the local day are taken). The app asks for at most 25 places per load and caches each for 30 minutes, which stays under the free plan's 60 calls a minute.
- Leave the patch out to get an app without any weather code. With the patch, turn weather off under Settings > Clock > Weather from Open-Meteo. The app reads the setting when it starts, so close and reopen it after a change.
- City weather needs no permission. For the local weather, tap the weather line on the Clock tab and allow the approximate location. The app uses the last location Android already knows and never asks for a new fix.
- The app sends the source (Open-Meteo, or OpenWeatherMap with a key) the coordinates of your cities and, with the permission, your approximate location, rounded to about 1 km, plus what any HTTPS request carries, such as your IP address. It sends no account or device ID. With OpenWeatherMap it also sends your key.
- Data is cached for 30 minutes. Without a network the app keeps the last weather it had.
- Weather data by Open-Meteo.com, under CC BY 4.0, or by OpenWeatherMap.org with a key.
- To check that it works, run `adb logcat -s UnclockWeather`. Each load logs a line like `Open-Meteo.com weather for 3 of 3 places`. The key is never logged.

### Telemetry

**Remove telemetry** turns off what the phone and the watch Clock log for Google:

- Usage events, such as alarm, timer and settings actions, are dropped before a log is built. On the watch this includes the alarm sync events, which only feed the usage logs.
- Primes, Google's performance library, does not start, so it records no startup, memory, battery, jank, crash or app exit metrics.
- Any Clearcut log that still comes from a bundled library, such as the push notification client on the phone or the tile usage logs on the watch, ends without reaching Play services.

It leaves alone what needs the network to work or that you start yourself: the city search, the time zone lookup, weather, Help & feedback, and the push notification and flag sync clients. On the watch it also leaves the usage reporting check alone. Every few hours the app asks Play services whether usage reporting is on. That sends nothing about the app, and the watch's log queue only empties once it has the answer.

### Tested with

- Phone: Pixel 10 Pro XL, Clock `9.3 (1033234942)` (version code 76133281), the APKM bundle from APKMirror.
- Watch: OnePlus Watch 4 (Wear OS 6), Clock for Wear OS `6.12.195.877790408` (version code 60326770, armeabi-v7a APK).
- Both apps patched with Morphe Manager (one keystore) and installed with adb.

The phone app requires Pixel phone features, so the patched phone app only installs on Pixel phones.

### Sign both apps with the same key

The phone and the watch app only see each other when both have the same package name and the same signing certificate. Morphe signs every patched app with a keystore, so patch both apps with the same one:

- Patch both apps in the same Morphe Manager, or both in the same Morphe Desktop install. Each keeps one keystore and reuses it.
- To use Morphe Manager for one app and Morphe Desktop for the other, move the keystore. Morphe Manager imports and exports it under Settings > Advanced. Morphe Desktop exports it under Settings > Signing > Export.
- Without `--keystore`, the CLI signs with the keystore configured in Morphe Desktop (export it from Settings > Signing). To be sure both runs use the same key, pass the same keystore file to both. The file must already exist. If it needs a password or an alias other than the default, add `--keystore-password`, `--keystore-entry-alias` and `--keystore-entry-password`.

  ```
  java -jar morphe-desktop-*-all.jar patch -p patches-*.mpp --keystore clock-sync.keystore -o clock-phone-patched.apk clock-phone.apkm
  java -jar morphe-desktop-*-all.jar patch -p patches-*.mpp --keystore clock-sync.keystore -o clock-watch-patched.apk clock-watch.apk
  ```

To check, run `apksigner verify --print-certs` on both patched APKs. The `SHA-256 digest` lines must be the same.

### Install

1. If an older patched copy of Clock with another package name or another signing key is installed, uninstall it on both devices. Android does not update an app signed with a different key, and the alarms are not moved to the new app.
2. Phone: `adb -s PHONE_SERIAL install clock-phone-patched.apk`.
3. Watch: Morphe Manager can patch the Wear OS Clock (it shows "For the Wear OS build") but cannot install it on a watch, so copy the patched APK to a computer and use adb. Under Developer options, turn on ADB debugging and Wireless debugging. Pair with `adb pair WATCH_IP:PAIR_PORT`, connect with `adb connect WATCH_IP:CONNECT_PORT`, then run `adb -s WATCH_SERIAL install clock-watch-patched.apk`.
4. Open the patched Clock on both devices and allow notifications. If the watch app never asks, run `adb -s WATCH_SERIAL shell pm grant dev.senatorhaa.unclock android.permission.POST_NOTIFICATIONS`.
5. In the patched phone Clock, open Settings > Alarms > Alarm sync, select the watch and confirm.

On the phone the stock Clock stays installed and keeps its own alarms. To stop them, delete them in the stock app or disable it with `adb -s PHONE_SERIAL shell pm disable-user --user 0 com.google.android.deskclock` (undo with `pm enable`).

### Build the Wear OS app from a script

`scripts/build-wear-apk.sh STOCK_WATCH_APK OUTPUT_DIR` patches a Clock for Wear OS APK you already have and signs it with your keystore. It first checks that the file is exactly the tested build (6.12.195.877790408) and refuses anything else. It never downloads an APK.

```
MORPHE_CLI_JAR=path/to/morphe-desktop.jar CLOCK_KEYSTORE=path/to/clock.keystore \
  scripts/build-wear-apk.sh watch-6.12.195.apk out
```

Use the same keystore that signs the phone app. `scripts/build-wear-apk.sh --check-update` reads the public release feed and tells you if a newer Wear OS build exists. The patches are only tested against 6.12.195.877790408, and Google renames internal classes between builds, so a newer build needs a check first.

No patched Google APK is distributed from this repo.

### Known limits

- Weather shows the current temperature, today's high and low, and an icon. Tapping a city's weather does not open a forecast.
- The stock Clock for Wear OS does not install on a watch that is not a Pixel Watch, so there the patched app is the only Clock. On the phone, the stock and the patched Clock work side by side.
- Some names in the apps still use the stock package name. The scripts this approach is based on left them the same way:
  - On the watch, the `taskAffinity` of the launcher activities (`com.google.android.deskclock.*_LAUNCHER`).
  - On the watch, the retail mode tiles, which open activities of the stock package `com.google.android.deskclock`.
  - Intent action names and phenotype meta-data names.
  - On the phone, the intent filter host `com.google.android.deskclock` and the URI `content://com.google.android.deskclock/instances`.

## 🩹 Patches list

<!-- PATCHES_START -->
> **[v1.2.0-dev.10](https://github.com/senatorhaa/morphe-patches/releases/tag/v1.2.0-dev.10)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`dev`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**7 patches** across **2 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Clock**](PATCHES.md#clock-comgoogleandroiddeskclock) | 5 | `9.3 (1033234942)` | [`com.google.android.deskclock`](https://play.google.com/store/apps/details?id=com.google.android.deskclock) |
| 2 | [**Clock (Wear OS)**](PATCHES.md#clock-wear-os-comgoogleandroiddeskclock) | 2 | `6.12.195.877790408` | [`com.google.android.deskclock`](https://play.google.com/store/apps/details?id=com.google.android.deskclock) |
<!-- PATCHES_END -->

### 🛠️ Building locally

- Run `./gradlew buildAndroid`
- The built patches .mpp file is found in `patches/build/libs/patches-*.mpp`
- Patch the mpp file using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop)
  like any other patch bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

Senator Patches are licensed under the [GNU General Public License v3.0](LICENSE)
