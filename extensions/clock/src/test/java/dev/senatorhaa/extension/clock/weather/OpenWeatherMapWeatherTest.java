package dev.senatorhaa.extension.clock.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;

public class OpenWeatherMapWeatherTest {
    private static final String KEY = "TESTKEY123";
    private static final long MINUTE = 60_000L;

    /** Berlin, 2025-12-16 13:20 local (UTC+1). Light rain, 3.4 C. */
    private static final String WEATHER = "{\"coord\":{\"lon\":13.41,\"lat\":52.52},"
            + "\"weather\":[{\"id\":500,\"main\":\"Rain\",\"description\":\"light rain\",\"icon\":\"10d\"}],"
            + "\"base\":\"stations\",\"main\":{\"temp\":3.4,\"feels_like\":1.0,\"temp_min\":2.9,\"temp_max\":4.0,"
            + "\"pressure\":1012,\"humidity\":80},\"visibility\":10000,\"wind\":{\"speed\":3.1,\"deg\":240},"
            + "\"clouds\":{\"all\":90},\"dt\":1765890000,"
            + "\"sys\":{\"type\":2,\"id\":2011538,\"country\":\"DE\",\"sunrise\":1765869120,\"sunset\":1765897380},"
            + "\"timezone\":3600,\"id\":2950159,\"name\":\"Berlin\",\"cod\":200}";

    /** Four slots on the local day of WEATHER and one after local midnight, which must not count. */
    private static final String FORECAST = "{\"cod\":\"200\",\"message\":0,\"cnt\":5,\"list\":["
            + slot(1765886400L, 2.8, 3.9)
            + "," + slot(1765897200L, 2.0, 3.1)
            + "," + slot(1765908000L, 0.5, 1.9)
            + "," + slot(1765918800L, -0.7, 0.9)
            + "," + slot(1765929600L, -3.0, 9.0)
            + "],\"city\":{\"id\":2950159,\"name\":\"Berlin\",\"timezone\":3600,"
            + "\"sunrise\":1765869120,\"sunset\":1765897380}}";

    private static String slot(long dt, double min, double max) {
        return "{\"dt\":" + dt + ",\"main\":{\"temp\":1.0,\"temp_min\":" + min + ",\"temp_max\":" + max
                + "},\"weather\":[{\"id\":500}]}";
    }

    private static final Coordinate BERLIN_PLACE = new Coordinate(52.52, 13.41);

    /** Answers both endpoints and records every URL. */
    private static final class FakeOpenWeatherMap implements OpenMeteoWeather.Http {
        final List<String> urls = new ArrayList<>();

        @Override
        public String get(String url) {
            urls.add(url);
            return url.contains("/data/2.5/forecast") ? FORECAST : WEATHER;
        }
    }

    private static OpenWeatherMapWeather source(OpenMeteoWeather.Http http, AtomicLong clock) {
        return new OpenWeatherMapWeather(http, clock::get, KEY);
    }

    @Test
    public void urlsUseHttpsMetricUnitsAndDotDecimals() {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try {
            Coordinate place = new Coordinate(-33.8688, 151.2093);
            assertEquals("https://api.openweathermap.org/data/2.5/weather?lat=-33.87&lon=151.21&units=metric&appid="
                    + KEY, OpenWeatherMapWeather.weatherUrl(place, KEY));
            assertEquals("https://api.openweathermap.org/data/2.5/forecast?lat=-33.87&lon=151.21&units=metric&appid="
                    + KEY, OpenWeatherMapWeather.forecastUrl(place, KEY));
        } finally {
            Locale.setDefault(saved);
        }
    }

    @Test
    public void parsesCurrentWeatherAndTheLocalDaysHighAndLow() throws Exception {
        Forecast f = OpenWeatherMapWeather.parse(WEATHER, FORECAST);
        assertEquals(3.4f, f.temperature, 0.001f);
        assertEquals("SCATTERED_SHOWERS", f.condition);
        assertEquals(3.9f, f.high, 0.001f);
        assertEquals(-0.7f, f.low, 0.001f);
        assertEquals(Long.valueOf(1765869120L), f.sunriseEpochSeconds);
        assertEquals(Long.valueOf(1765897380L), f.sunsetEpochSeconds);
        assertEquals(3600, f.utcOffsetSeconds);
    }

    @Test
    public void currentTemperatureWidensTheRangeWhenNoSlotLeftToday() throws Exception {
        String evening = FORECAST.replace("1765886400", "1765929600").replace("1765897200", "1765929600")
                .replace("1765908000", "1765929600").replace("1765918800", "1765929600");
        Forecast f = OpenWeatherMapWeather.parse(WEATHER, evening);
        assertEquals(3.4f, f.high, 0.001f);
        assertEquals(3.4f, f.low, 0.001f);
    }

    @Test
    public void missingSunTimesBecomeNull() throws Exception {
        String polar = WEATHER.replace(",\"sunrise\":1765869120,\"sunset\":1765897380", "");
        Forecast f = OpenWeatherMapWeather.parse(polar, FORECAST);
        assertNull(f.sunriseEpochSeconds);
        assertNull(f.sunsetEpochSeconds);
    }

    @Test
    public void errorAnswerBecomesAnIOExceptionWithoutTheKey() {
        String body = "{\"cod\":401,\"message\":\"Invalid API key.\"}";
        try {
            OpenWeatherMapWeather.parse(body, FORECAST);
            fail("expected IOException");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("Invalid API key"));
            assertFalse(expected.getMessage().contains(KEY));
        } catch (Exception other) {
            fail("expected IOException, got " + other);
        }
    }

    @Test
    public void errorsNeverCarryTheKey() {
        OpenMeteoWeather.Http failing = url -> {
            throw new IOException("connect failed for " + url);
        };
        try {
            source(failing, new AtomicLong()).fetch(Collections.singletonList(BERLIN_PLACE));
            fail("expected IOException");
        } catch (Exception e) {
            assertTrue(e instanceof IOException);
            assertTrue(e.getMessage().contains("connect failed"));
            assertFalse(e.getMessage().contains(KEY));
        }
    }

    @Test
    public void fetchAsksOncePerPlaceForEachEndpointAndKeepsTheResultThirtyMinutes() throws Exception {
        FakeOpenWeatherMap http = new FakeOpenWeatherMap();
        AtomicLong clock = new AtomicLong(1_000_000L);
        OpenWeatherMapWeather weather = source(http, clock);

        Map<String, Forecast> first = weather.fetch(Collections.singletonList(BERLIN_PLACE));
        assertEquals(2, http.urls.size());
        assertEquals(3.4f, first.get(BERLIN_PLACE.key()).temperature, 0.001f);

        clock.addAndGet(29 * MINUTE);
        weather.fetch(Collections.singletonList(BERLIN_PLACE));
        assertEquals(2, http.urls.size());

        clock.addAndGet(2 * MINUTE);
        weather.fetch(Collections.singletonList(BERLIN_PLACE));
        assertEquals(4, http.urls.size());
    }

    @Test
    public void fetchStaysUnderTheFreeMinuteQuota() throws Exception {
        FakeOpenWeatherMap http = new FakeOpenWeatherMap();
        List<Coordinate> many = new ArrayList<>();
        for (int i = 0; i < 40; i++) many.add(new Coordinate(i, i));
        Map<String, Forecast> result = source(http, new AtomicLong()).fetch(many);
        assertTrue(http.urls.size() <= 60);
        assertEquals(OpenWeatherMapWeather.MAX_PLACES, result.size());
        assertTrue(result.containsKey(many.get(0).key()));
        assertFalse(result.containsKey(many.get(39).key()));
    }

    @Test
    public void namesTheSource() {
        assertEquals("OpenWeatherMap.org", source(new FakeOpenWeatherMap(), new AtomicLong()).attribution());
    }
}
