package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourceXml

internal const val COARSE_LOCATION = "android.permission.ACCESS_COARSE_LOCATION"
internal const val SETTINGS_KEY = "unclock_open_meteo_weather"

/** The local weather uses the approximate location. The stock app asks Google Weather instead. */
internal fun addLocationPermission() {
    resourceXml("AndroidManifest.xml").use { manifest ->
        if (manifest.elements("uses-permission").any { it.attribute("android:name") == COARSE_LOCATION }) return@use
        val application = manifest.elements("application").firstOrNull()
            ?: throw PatchException("No application element in the manifest")
        manifest.root.insertChild(application.index, "uses-permission") {
            setAttribute("android:name", COARSE_LOCATION)
        }
    }
}

/** A switch under Settings > Clock, after the temperature unit, copied from the "display seconds" switch. */
internal fun addWeatherSwitch() {
    resourceXml("res/xml/settings.xml").use { settings ->
        val anchor = settings.elementByAttributeOrNull("android:key", "temperature_units")
            ?: throw PatchException("No temperature_units preference in the settings XML")
        val template = settings.elementByAttributeOrNull("android:key", "display_clock_seconds")
            ?: throw PatchException("No display_clock_seconds switch in the settings XML")
        val parent = anchor.parent ?: throw PatchException("temperature_units has no parent")
        parent.insertCopy(anchor.index + 1, template).apply {
            setAttribute("android:key", SETTINGS_KEY)
            setAttribute("android:title", "Weather from Open-Meteo")
            setAttribute("android:summary", "Shows weather from Open-Meteo.com. Restart the app after a change.")
            setAttribute("android:defaultValue", "true")
            removeAttribute("android:dependency")
        }
    }
}

internal const val PERMISSION_ACTIVITY = "dev.senatorhaa.extension.clock.weather.LocationPermissionActivity"

/** The extension's permission activity. Extensions ship code only, so the patch declares it. */
internal fun addPermissionActivity() {
    resourceXml("AndroidManifest.xml").use { manifest ->
        val application = manifest.elements("application").firstOrNull()
            ?: throw PatchException("No application element in the manifest")
        application.appendChild("activity") {
            setAttribute("android:name", PERMISSION_ACTIVITY)
            setAttribute("android:exported", "false")
            setAttribute("android:excludeFromRecents", "true")
            setAttribute("android:noHistory", "true")
            setAttribute("android:theme", "@android:style/Theme.Translucent.NoTitleBar")
        }
    }
}
