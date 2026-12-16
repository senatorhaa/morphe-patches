package dev.senatorhaa.extension.clock.weather;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Current weather, today's high and low, sunrise and sunset from OpenWeatherMap's free endpoints. One Call 3.0
 * needs a subscription with a card, so this asks /data/2.5/weather and /data/2.5/forecast for each place.
 */
public final class OpenWeatherMapWeather implements WeatherSource {
    static final String WEATHER_URL = "https://api.openweathermap.org/data/2.5/weather";
    static final String FORECAST_URL = "https://api.openweathermap.org/data/2.5/forecast";
    /** Two requests per place against the free plan's 60 calls a minute. */
    static final int MAX_PLACES = 25;

    private final OpenMeteoWeather.Http http;
    private final LongSupplier clock;
    private final String key;
    private final ForecastCache cache = new ForecastCache();

    public OpenWeatherMapWeather(OpenMeteoWeather.Http http, LongSupplier clock, String key) {
        this.http = http;
        this.clock = clock;
        this.key = key;
    }

    @Override
    public String attribution() {
        return "OpenWeatherMap.org";
    }

    /** Places not in the cache are asked for one by one, the first MAX_PLACES of them. */
    @Override
    public Map<String, Forecast> fetch(Collection<Coordinate> places) throws IOException, JSONException {
        long now = clock.getAsLong();
        Map<String, Forecast> result = new HashMap<>();
        for (Coordinate place : places) {
            if (result.size() >= MAX_PLACES) break;
            String placeKey = place.key();
            Forecast forecast = cache.get(placeKey, now);
            if (forecast == null) {
                forecast = load(place);
                cache.put(placeKey, forecast, now);
            }
            result.put(placeKey, forecast);
        }
        return result;
    }

    private Forecast load(Coordinate place) throws IOException, JSONException {
        try {
            return parse(http.get(weatherUrl(place, key)), http.get(forecastUrl(place, key)));
        } catch (IOException e) {
            // Failed requests can carry the URL, and the URL carries the key.
            throw new IOException(e.getMessage() == null ? "OpenWeatherMap request failed"
                    : e.getMessage().replace(key, "***"));
        }
    }

    static String weatherUrl(Coordinate place, String key) {
        return WEATHER_URL + query(place, key);
    }

    static String forecastUrl(Coordinate place, String key) {
        return FORECAST_URL + query(place, key);
    }

    private static String query(Coordinate place, String key) {
        return "?lat=" + place.latitudeText() + "&lon=" + place.longitudeText() + "&units=metric&appid=" + key;
    }

    /**
     * The free plan has no daily summary. The high and low come from the forecast's 3-hour slots that fall on the
     * place's current local day, plus the current temperature, so they never leave out what is happening now.
     */
    static Forecast parse(String weatherBody, String forecastBody) throws IOException, JSONException {
        JSONObject weather = checked(new JSONObject(weatherBody));
        JSONObject forecast = checked(new JSONObject(forecastBody));
        int offset = weather.getInt("timezone");
        double temperature = weather.getJSONObject("main").getDouble("temp");
        long today = Math.floorDiv(weather.getLong("dt") + offset, 86_400L);

        double high = temperature;
        double low = temperature;
        JSONArray slots = forecast.getJSONArray("list");
        for (int i = 0; i < slots.length(); i++) {
            JSONObject slot = slots.getJSONObject(i);
            if (Math.floorDiv(slot.getLong("dt") + offset, 86_400L) != today) continue;
            JSONObject main = slot.getJSONObject("main");
            high = Math.max(high, main.getDouble("temp_max"));
            low = Math.min(low, main.getDouble("temp_min"));
        }

        JSONObject sys = weather.optJSONObject("sys");
        return new Forecast(
                (float) temperature,
                OwmCodes.conditionName(weather.getJSONArray("weather").getJSONObject(0).getInt("id")),
                (float) high,
                (float) low,
                // Polar days and nights have no sunrise or sunset.
                sys != null && sys.has("sunrise") ? sys.getLong("sunrise") : null,
                sys != null && sys.has("sunset") ? sys.getLong("sunset") : null,
                offset);
    }

    /** Errors come as {"cod":401,"message":"..."}, while successes have cod 200 as a number or a string. */
    private static JSONObject checked(JSONObject body) throws IOException {
        int code = Integer.parseInt(body.optString("cod", "200"));
        if (code != 200) throw new IOException("OpenWeatherMap error " + code + ": " + body.optString("message"));
        return body;
    }
}
