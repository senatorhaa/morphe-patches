# Patches

> Generated from `patches-list.json` — **v1.2.0-dev.11** (`dev`) · **8 patches** across **2 apps** · back to [README](README.md)

---

## Clock (com.google.android.deskclock)

**Supported versions:** `9.3 (1033234942)`

| Patch | Details |
|---|---|
| **Add microG-RE support** | Makes the phone Clock use microG-RE instead of Google Play services, and tells microG-RE to report the stock Clock's package name and signing certificate to Google. The watch connection keeps using Google Play services. Install microG-RE first. |
| **Change package name** | Changes the package name to dev.senatorhaa.unclock and the app name to Clock (phone) or Clock (Wear OS) (watch), so the app installs next to the stock Clock. Patch the phone and the watch app with the same signing key, or they do not sync alarms.<br><sub>Options: Package name, App name</sub> |
| **Fix online city search** | Sends the stock Clock's package name and certificate to the Places API, whose key only accepts the stock app. Without it the world clock city search shows "Go online for more cities". |
| **Open-Meteo weather** | Shows weather in the Clock tab and the world clock, from Open-Meteo.com or, with an API key, from OpenWeatherMap.org. Google Weather only answers the stock Clock, so the renamed app shows no weather without this. Adds a switch in the app's settings and asks for the approximate location for the local weather.<br><sub>Options: OpenWeatherMap API key</sub> |
| **Remove telemetry** | Stops the app from recording usage events and Primes performance metrics (startup, memory, battery, crashes) and from sending any Clearcut logs to Google through Play services. |

---

## Clock (Wear OS) (com.google.android.deskclock)

**Supported versions:** `6.12.195.877790408`

| Patch | Details |
|---|---|
| **Allow non-Pixel watches** | Lets the app install and start on Wear OS watches that are not a Pixel Watch, and turns on alarm sync with the phone there. |
| **Change package name** | Changes the package name to dev.senatorhaa.unclock and the app name to Clock (phone) or Clock (Wear OS) (watch), so the app installs next to the stock Clock. Patch the phone and the watch app with the same signing key, or they do not sync alarms.<br><sub>Options: Package name, App name</sub> |
| **Remove telemetry** | Stops the app from recording usage events and Primes performance metrics (startup, memory, battery, crashes) and from sending any Clearcut logs to Google through Play services. |

---
