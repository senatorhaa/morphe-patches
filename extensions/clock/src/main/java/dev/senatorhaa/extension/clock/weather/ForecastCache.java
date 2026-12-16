package dev.senatorhaa.extension.clock.weather;

import java.util.HashMap;
import java.util.Map;

/** Forecasts by Coordinate.key(), each kept for 30 minutes. */
final class ForecastCache {
    static final long TTL_MILLIS = 30 * 60 * 1000L;

    private final Map<String, Forecast> forecasts = new HashMap<>();
    private final Map<String, Long> fetchedAt = new HashMap<>();

    synchronized Forecast get(String key, long nowMillis) {
        Long time = fetchedAt.get(key);
        if (time == null || nowMillis < time || nowMillis - time >= TTL_MILLIS) return null;
        return forecasts.get(key);
    }

    synchronized void put(String key, Forecast forecast, long nowMillis) {
        forecasts.put(key, forecast);
        fetchedAt.put(key, nowMillis);
    }
}
