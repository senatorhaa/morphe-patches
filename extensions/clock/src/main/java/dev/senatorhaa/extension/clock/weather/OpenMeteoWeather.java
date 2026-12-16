package dev.senatorhaa.extension.clock.weather;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Current weather, today's high and low, sunrise and sunset from Open-Meteo. */
public final class OpenMeteoWeather implements WeatherSource {
    /** Loads a URL and returns the response body. */
    public interface Http {
        String get(String url) throws IOException;
    }

    static final String BASE_URL = "https://api.open-meteo.com/v1/forecast";
    static final String USER_AGENT = "unClock weather";
    static final int CONNECT_TIMEOUT_MILLIS = 5_000;
    static final int READ_TIMEOUT_MILLIS = 10_000;

    private final Http http;
    private final LongSupplier clock;
    private final ForecastCache cache = new ForecastCache();

    public OpenMeteoWeather(Http http, LongSupplier clock) {
        this.http = http;
        this.clock = clock;
    }

    @Override
    public String attribution() {
        return "Open-Meteo.com";
    }

    /** Places not in the cache are asked for in one request. */
    @Override
    public Map<String, Forecast> fetch(Collection<Coordinate> places) throws IOException, JSONException {
        long now = clock.getAsLong();
        Map<String, Forecast> result = new HashMap<>();
        Map<String, Coordinate> missing = new LinkedHashMap<>();
        for (Coordinate place : places) {
            String key = place.key();
            Forecast cached = cache.get(key, now);
            if (cached != null) result.put(key, cached);
            else missing.put(key, place);
        }
        if (missing.isEmpty()) return result;

        List<Forecast> fetched = parse(http.get(buildUrl(new ArrayList<>(missing.values()))));
        if (fetched.size() != missing.size()) {
            throw new IOException("Asked Open-Meteo for " + missing.size() + " places, got " + fetched.size());
        }
        int i = 0;
        for (String key : missing.keySet()) {
            Forecast forecast = fetched.get(i++);
            cache.put(key, forecast, now);
            result.put(key, forecast);
        }
        return result;
    }

    static String buildUrl(List<Coordinate> places) {
        StringBuilder latitudes = new StringBuilder();
        StringBuilder longitudes = new StringBuilder();
        for (Coordinate place : places) {
            if (latitudes.length() > 0) {
                latitudes.append(',');
                longitudes.append(',');
            }
            latitudes.append(place.latitudeText());
            longitudes.append(place.longitudeText());
        }
        return BASE_URL + "?latitude=" + latitudes + "&longitude=" + longitudes
                + "&current=temperature_2m,weather_code"
                + "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset"
                + "&timezone=auto&timeformat=unixtime&forecast_days=1";
    }

    /** Open-Meteo answers one place with an object and several places with an array, in request order. */
    static List<Forecast> parse(String body) throws IOException, JSONException {
        Object value = new JSONTokener(body).nextValue();
        List<Forecast> forecasts = new ArrayList<>();
        if (value instanceof JSONArray) {
            JSONArray array = (JSONArray) value;
            for (int i = 0; i < array.length(); i++) forecasts.add(parsePlace(array.getJSONObject(i)));
        } else if (value instanceof JSONObject) {
            forecasts.add(parsePlace((JSONObject) value));
        } else {
            throw new IOException("Unexpected Open-Meteo answer: " + body);
        }
        return forecasts;
    }

    private static Forecast parsePlace(JSONObject place) throws IOException, JSONException {
        if (place.optBoolean("error", false)) {
            throw new IOException("Open-Meteo error: " + place.optString("reason"));
        }
        JSONObject current = place.getJSONObject("current");
        JSONObject daily = place.getJSONObject("daily");
        return new Forecast(
                (float) current.getDouble("temperature_2m"),
                WmoCodes.conditionName(current.getInt("weather_code")),
                (float) daily.getJSONArray("temperature_2m_max").getDouble(0),
                (float) daily.getJSONArray("temperature_2m_min").getDouble(0),
                // Polar days and nights have no sunrise or sunset.
                optionalTime(daily.getJSONArray("sunrise")),
                optionalTime(daily.getJSONArray("sunset")),
                place.getInt("utc_offset_seconds"));
    }

    private static Long optionalTime(JSONArray values) throws JSONException {
        return values.isNull(0) ? null : values.getLong(0);
    }

    public static String httpGet(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
        connection.setReadTimeout(READ_TIMEOUT_MILLIS);
        connection.setRequestProperty("User-Agent", USER_AGENT);
        try {
            int code = connection.getResponseCode();
            InputStream stream = code < 400 ? connection.getInputStream() : connection.getErrorStream();
            String body = stream == null ? "" : readAll(stream);
            if (code >= 400) throw new IOException("Open-Meteo HTTP " + code + ": " + body);
            return body;
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream stream) throws IOException {
        try (InputStream in = stream) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
