package dev.senatorhaa.extension.clock.weather;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Called from the patched Clock. With the in-app switch off, every hook keeps the stock behavior. */
public final class WeatherHooks {
    static final String TAG = "UnclockWeather";
    static final String CURRENT_LOCATION_ID = "current_location";
    /** WeatherSet states, as WeatherSet.toString names them. */
    static final int STATE_ENABLED = 1;
    static final int STATE_WEATHER_APP_NOT_AVAILABLE = 4;
    static final int STATE_WEATHER_APP_TOO_OLD = 5;
    /** Temperature.toString prints unit 1 as FAHRENHEIT and anything else as CELSIUS. */
    static final int UNIT_CELSIUS = 2;

    private static volatile WeatherSource source;
    private static volatile Context appContext;

    private WeatherHooks() {}

    /** Runs at the start of the weather loader. Returns the weather set to use, or null to run the stock loader. */
    public static Object loadWeather(Object loader) {
        Context context;
        try {
            context = WeatherBridge.context(loader);
            remember(context);
        } catch (Throwable t) {
            Log.e(TAG, "No Context in the weather loader", t);
            return null;
        }
        try {
            if (!enabled(context)) {
                Log.i(TAG, "Open-Meteo weather is switched off");
                return null;
            }
            return load(context, loader);
        } catch (Throwable t) {
            Log.w(TAG, "Open-Meteo weather failed, keeping the previous weather", t);
            try {
                Object previous = WeatherBridge.previousSet(loader);
                if (previous != null) return previous;
                return WeatherBridge.weatherSet(STATE_ENABLED, Collections.emptyList(),
                        featureState(LocalLocation.isPermitted(context)));
            } catch (Throwable t2) {
                Log.e(TAG, "Cannot build an empty weather set", t2);
                return null;
            }
        }
    }

    /** Replaces the check that Google Weather is installed. True keeps weather on; false runs the stock check. */
    public static boolean isWeatherAppAvailable(Context context) {
        remember(context);
        return enabled(context);
    }

    /** Turns "no Weather app" and "Weather app too old" into ENABLED. Other states stay. */
    public static int weatherState(int state) {
        if ((state == STATE_WEATHER_APP_NOT_AVAILABLE || state == STATE_WEATHER_APP_TOO_OLD)
                && enabled(appContext)) {
            Log.i(TAG, "Weather state " + state + " -> " + STATE_ENABLED);
            return STATE_ENABLED;
        }
        if (state != STATE_ENABLED) Log.i(TAG, "Weather state " + state);
        return state;
    }

    /** True makes the app use the loader the patch hooks, never the newer Google Weather API. */
    public static boolean useLegacyLoader() {
        return enabled(appContext);
    }

    /** The in-app switch. A failure reads as off, so the hooks keep the stock behavior and never throw into it. */
    static boolean enabled(Context context) {
        try {
            return Settings.isEnabled(context);
        } catch (Throwable t) {
            Log.w(TAG, "Cannot read the weather switch", t);
            return false;
        }
    }

    static void remember(Context context) {
        if (context != null && appContext == null) appContext = context.getApplicationContext();
    }

    /** Replaces the intent to Google Weather's opt-in screen. Null keeps the stock intent. */
    public static Intent optInIntent(String source) {
        Context context = appContext;
        if (context == null || !enabled(context)) return null;
        Log.i(TAG, "Weather opt-in tap from " + source + ", asking for the location");
        return new Intent().setClassName(context.getPackageName(), LocationPermissionActivity.class.getName());
    }

    private static Object load(Context context, Object loader) throws Exception {
        Map<String, Coordinate> places = new LinkedHashMap<>();
        for (Object city : WeatherBridge.cities(loader)) {
            double[] coordinates = WeatherBridge.cityCoordinates(city);
            if (coordinates != null) {
                places.put(WeatherBridge.cityId(city), new Coordinate(coordinates[0], coordinates[1]));
            }
        }
        boolean permitted = LocalLocation.isPermitted(context);
        Coordinate here = permitted ? LocalLocation.lastKnown(context) : null;
        if (here != null) places.put(CURRENT_LOCATION_ID, here);

        WeatherSource weather = source();
        Map<String, Forecast> forecasts = weather.fetch(places.values());
        Object attributions = WeatherBridge.immutableList(new Object[] {weather.attribution()});
        Object now = WeatherBridge.instant(System.currentTimeMillis());
        List<Object> weathers = new ArrayList<>();
        for (Map.Entry<String, Coordinate> place : places.entrySet()) {
            Forecast f = forecasts.get(place.getValue().key());
            if (f == null) continue;
            weathers.add(WeatherBridge.weather(
                    place.getKey(),
                    attributions,
                    condition(f.condition),
                    WeatherBridge.temperature(f.temperature, UNIT_CELSIUS),
                    WeatherBridge.temperature(f.high, UNIT_CELSIUS),
                    WeatherBridge.temperature(f.low, UNIT_CELSIUS),
                    time(f.sunriseEpochSeconds, f.utcOffsetSeconds),
                    time(f.sunsetEpochSeconds, f.utcOffsetSeconds),
                    now));
            Log.i(TAG, place.getKey() + ": " + f.condition);
        }
        if (permitted && here == null) {
            // No fix to ask about, so keep the local weather the app already shows.
            Object previous = WeatherBridge.previousSet(loader);
            Object kept = previous == null ? null : WeatherBridge.previousWeather(previous, CURRENT_LOCATION_ID);
            if (kept != null) weathers.add(kept);
        }
        Log.i(TAG, weather.attribution() + " weather for " + weathers.size() + " of " + places.size() + " places, location "
                + (!permitted ? "not allowed" : here == null ? "unknown" : "found"));
        return WeatherBridge.weatherSet(STATE_ENABLED, weathers, featureState(permitted));
    }

    /** OpenWeatherMap when the patch got a key, else Open-Meteo. The key is never logged. */
    private static WeatherSource source() {
        WeatherSource current = source;
        if (current == null) {
            current = chooseSource(WeatherBridge.openWeatherMapKey());
            source = current;
        }
        return current;
    }

    static WeatherSource chooseSource(String key) {
        String trimmed = key == null ? "" : key.trim();
        if (trimmed.isEmpty()) {
            return new OpenMeteoWeather(OpenMeteoWeather::httpGet, System::currentTimeMillis);
        }
        return new OpenWeatherMapWeather(OpenMeteoWeather::httpGet, System::currentTimeMillis, trimmed);
    }

    /** Null when the sun does not rise or set; the app then uses the city's own time. */
    private static Object time(Long epochSeconds, int utcOffsetSeconds) {
        return epochSeconds == null ? null : WeatherBridge.zonedDateTime(epochSeconds * 1000L, utcOffsetSeconds);
    }

    private static Object condition(String name) {
        for (Object value : WeatherBridge.conditions()) {
            if (((Enum<?>) value).name().equals(name)) return value;
        }
        throw new IllegalStateException("No weather condition " + name);
    }

    private static Object featureState(boolean permitted) {
        String name = permitted ? "REQUIREMENT_MET" : "REQUIREMENT_MISSING_PERMISSION";
        for (Object value : WeatherBridge.featureStates()) {
            if (((Enum<?>) value).name().equals(name)) return value;
        }
        throw new IllegalStateException("No local weather requirement " + name);
    }
}
