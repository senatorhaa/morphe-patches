package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string

/** WeatherDAO's loader, a Callable that asks Google Weather for city weather, local weather and the feature state. */
internal object WeatherLoaderFingerprint : Fingerprint(
    name = "call",
    returnType = "Ljava/lang/Object;",
    parameters = listOf(),
    filters = listOf(
        string("Failed to load weather data"),
        string("com/android/deskclock/data/WeatherDAO"),
        string("loadWeather"),
    ),
)

/** WeatherDAO's static check that the Google Weather app is installed and enabled. */
internal object WeatherAppCheckFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;"),
    filters = listOf(
        string("com.google.android.apps.weather"),
        methodCall(definingClass = "Landroid/content/pm/PackageManager;", name = "getPackageInfo"),
    ),
)

/** The weather model's state, ENABLED or why weather is off. The app computes it once per process. */
internal object WeatherStateFingerprint : Fingerprint(
    parameters = listOf(),
    filters = listOf(
        string("com.google.android.apps.weather"),
        string("com.android.deskclock.action.WEATHER_RUNTIME_DATA_UPDATE"),
    ),
)

/** Starts a weather load. Picks the newer Google Weather API when a server flag and the Weather app allow it. */
internal object WeatherLoadStartFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("com.google.android.apps.weather"),
        string("GetFixedLocationWeather"),
    ),
)

/** Builds the intent to Google Weather's opt-in screen, used by the weather promos and error rows. */
internal object WeatherOptInIntentFingerprint : Fingerprint(
    returnType = "Landroid/content/Intent;",
    parameters = listOf("Ljava/lang/String;"),
    filters = listOf(
        string("com.google.android.apps.weather.optin.ExternalOptInClockWeather"),
        string("OPT_IN_LAUNCH_SOURCE"),
    ),
)

/** toString of one place's weather. */
internal object WeatherToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    filters = listOf(
        string("Weather {id=%s, condition=%s, current=%s, high=%s, low=%s, sunrise=%s, sunset=%s, timeOfDay=%s}"),
    ),
)

/** toString of the weather set, which names the weather states. */
internal object WeatherSetToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    filters = listOf(string("WEATHER_APP_NOT_AVAILABLE")),
)

/** toString of a city; its first String field read is the city id. */
internal object CityToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    filters = listOf(
        string("City {id=%s, name=%s, fullName=%s, tz=%s, sunrise=%s, sunset=%s, timeOfDay=%s, weather=%s}"),
    ),
)
