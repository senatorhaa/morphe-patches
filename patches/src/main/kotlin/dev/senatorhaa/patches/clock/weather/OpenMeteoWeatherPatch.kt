package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_PHONE
import java.util.logging.Logger

internal const val EXTENSION_PACKAGE = "Ldev/senatorhaa/extension/clock/weather/"
internal const val HOOKS = "${EXTENSION_PACKAGE}WeatherHooks;"
internal const val BRIDGE = "${EXTENSION_PACKAGE}WeatherBridge;"

private val API_KEY_FORMAT = Regex("[A-Za-z0-9_-]+")

@Suppress("unused")
val openMeteoWeatherPatch = patch(
    name = "Open-Meteo weather",
    description = "Shows weather in the Clock tab and the world clock, from Open-Meteo.com or, with an API key, " +
        "from OpenWeatherMap.org. Google Weather only answers the stock Clock, so the renamed app shows no " +
        "weather without this. Adds a switch in the app's settings and asks for the approximate location for " +
        "the local weather.",
) {
    compatibleWith(COMPATIBILITY_CLOCK_PHONE)
    extendWith("extensions/clock.mpe")

    val openWeatherMapKey by stringOption(
        key = "openWeatherMapKey",
        default = "",
        title = "OpenWeatherMap API key",
        description = "Leave empty to use Open-Meteo, which needs no key. With a key from openweathermap.org, " +
            "the patch uses OpenWeatherMap instead. The key is stored in the patched app.",
    )

    execute {
        val key = openWeatherMapKey?.trim().orEmpty()
        if (key.isNotEmpty() && !API_KEY_FORMAT.matches(key)) {
            throw PatchException("The OpenWeatherMap API key may only hold letters, digits, - and _")
        }
        val provider = if (key.isEmpty()) "Open-Meteo" else "OpenWeatherMap"

        val model = findWeatherModel()
        writeWeatherBridge(model, key)
        hookWeatherLoader()
        hookWeatherAppCheck()
        hookWeatherState(model)
        hookLegacyLoader(model)
        hookOptInIntent()
        addLocationPermission()
        addPermissionActivity()
        addWeatherSwitch(provider)
        Logger.getLogger("OpenMeteoWeatherPatch").info("Weather model: $model, source: $provider")
    }
}
