package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.patch.patch
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_PHONE
import java.util.logging.Logger

internal const val EXTENSION_PACKAGE = "Ldev/senatorhaa/extension/clock/weather/"
internal const val HOOKS = "${EXTENSION_PACKAGE}WeatherHooks;"
internal const val BRIDGE = "${EXTENSION_PACKAGE}WeatherBridge;"

@Suppress("unused")
val openMeteoWeatherPatch = patch(
    name = "Open-Meteo weather",
    description = "Shows weather from Open-Meteo.com in the Clock tab and the world clock. Google Weather only " +
        "answers the stock Clock, so the renamed app shows no weather without this. Adds a switch in the " +
        "app's settings and asks for the approximate location for the local weather.",
) {
    compatibleWith(COMPATIBILITY_CLOCK_PHONE)
    extendWith("extensions/clock.mpe")

    execute {
        val model = findWeatherModel()
        writeWeatherBridge(model)
        hookWeatherLoader()
        hookWeatherAppCheck()
        hookWeatherState(model)
        hookLegacyLoader(model)
        hookOptInIntent()
        addLocationPermission()
        addPermissionActivity()
        addWeatherSwitch()
        Logger.getLogger("OpenMeteoWeatherPatch").info("Weather model: $model")
    }
}
