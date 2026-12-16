package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.patch
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_PHONE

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
        if (classDefByOrNull("${EXTENSION_PACKAGE}WmoCodes;") == null) {
            throw PatchException("The clock extension was not merged")
        }
    }
}
