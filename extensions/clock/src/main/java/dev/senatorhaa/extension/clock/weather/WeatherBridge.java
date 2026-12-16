package dev.senatorhaa.extension.clock.weather;

import android.content.Context;
import java.util.Collection;

/**
 * Reads and builds the Clock's weather objects. The patch replaces every method body at patch time with code
 * that uses the app's classes, which have different R8 names in each Clock build.
 */
public final class WeatherBridge {
    private WeatherBridge() {}

    /** The OpenWeatherMap API key the patch was given. Empty means use Open-Meteo. */
    public static String openWeatherMapKey() { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** The weather DAO's Context, read from the loader. */
    public static Context context(Object loader) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** The weather set the app had before this load, or null. */
    public static Object previousSet(Object loader) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** The weather with this id in a weather set from previousSet, or null. */
    public static Object previousWeather(Object weatherSet, String id) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** The cities the loader asks weather for. */
    public static Collection<?> cities(Object loader) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    public static String cityId(Object city) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** {latitude, longitude}, or null if the city has no coordinates. */
    public static double[] cityCoordinates(Object city) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** The values of the weather condition enum. */
    public static Object[] conditions() { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** The values of the local weather requirement enum (UNKNOWN, MET, MISSING_PERMISSION). */
    public static Object[] featureStates() { throw new UnsupportedOperationException("WeatherBridge stub"); }

    /** A temperature; unit 1 is Fahrenheit, 2 is Celsius. */
    public static Object temperature(float value, int unit) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    public static Object instant(long epochMillis) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    public static Object zonedDateTime(long epochMillis, int utcOffsetSeconds) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    public static Object immutableList(Object[] items) { throw new UnsupportedOperationException("WeatherBridge stub"); }

    public static Object weather(String id, Object attributions, Object condition, Object current, Object high,
            Object low, Object sunrise, Object sunset, Object now) {
        throw new UnsupportedOperationException("WeatherBridge stub");
    }

    public static Object weatherSet(int state, Collection<?> weathers, Object featureState) {
        throw new UnsupportedOperationException("WeatherBridge stub");
    }
}
