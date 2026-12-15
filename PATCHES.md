# Patches

> Generated from `patches-list.json` — **v1.2.0-dev.5** (`dev`) · **5 patches** across **2 apps** · back to [README](README.md)

---

## Clock (com.google.android.deskclock)

**Supported versions:** `9.3 (1033234942)`

| Patch | Details |
|---|---|
| **Add microG-RE support** | Makes the phone Clock use microG-RE instead of Google Play services, and tells microG-RE to report the stock Clock's package name and signing certificate to Google. The watch connection keeps using Google Play services. Install microG-RE first. |
| **Change package name** | Changes the package name to dev.senatorhaa.clocksync and the app name to unClock (phone) or unClock (Wear OS) (watch), so the app installs next to the stock Clock. Patch the phone and the watch app with the same signing key, or they do not sync alarms.<br><sub>Options: App name</sub> |
| **Fix online city search** | Sends the stock Clock's package name and certificate to the Places API, whose key only accepts the stock app. Without it the world clock city search shows "Go online for more cities". |

---

## Clock (Wear OS) (com.google.android.deskclock)

**Supported versions:** `6.12.195.877790408`

| Patch | Details |
|---|---|
| **Allow non-Pixel watches** | Lets the app install and start on Wear OS watches that are not a Pixel Watch, and turns on alarm sync with the phone there. |
| **Change package name** | Changes the package name to dev.senatorhaa.clocksync and the app name to unClock (phone) or unClock (Wear OS) (watch), so the app installs next to the stock Clock. Patch the phone and the watch app with the same signing key, or they do not sync alarms.<br><sub>Options: App name</sub> |

---
