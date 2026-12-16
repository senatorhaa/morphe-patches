package dev.senatorhaa.extension.clock.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;

public class OpenMeteoWeatherTest {
    private static final long MINUTE = 60_000L;

    private static final String BERLIN = "{\"latitude\":52.52,\"longitude\":13.42,\"utc_offset_seconds\":3600,"
            + "\"timezone\":\"Europe/Berlin\","
            + "\"current\":{\"time\":1765890000,\"interval\":900,\"temperature_2m\":3.4,\"weather_code\":61},"
            + "\"daily\":{\"time\":[1765839600],\"temperature_2m_max\":[5.1],\"temperature_2m_min\":[-0.7],"
            + "\"sunrise\":[1765869120],\"sunset\":[1765897380]}}";

    private static final String TOKYO = "{\"latitude\":35.7,\"longitude\":139.69,\"utc_offset_seconds\":32400,"
            + "\"timezone\":\"Asia/Tokyo\","
            + "\"current\":{\"time\":1765890000,\"interval\":900,\"temperature_2m\":9.0,\"weather_code\":0},"
            + "\"daily\":{\"time\":[1765810800],\"temperature_2m_max\":[12.2],\"temperature_2m_min\":[4.5],"
            + "\"sunrise\":[1765835700],\"sunset\":[1765871400]}}";

    private static final Coordinate BERLIN_PLACE = new Coordinate(52.52, 13.41);
    private static final Coordinate SYDNEY_PLACE = new Coordinate(-33.8688, 151.2093);

    /** Answers like Open-Meteo: one object for one place, an array for several. Records every URL. */
    private static final class FakeOpenMeteo implements OpenMeteoWeather.Http {
        final List<String> urls = new ArrayList<>();

        @Override
        public String get(String url) {
            urls.add(url);
            int places = url.split("latitude=")[1].split("&")[0].split(",").length;
            if (places == 1) return BERLIN;
            StringBuilder array = new StringBuilder("[");
            for (int i = 0; i < places; i++) {
                if (i > 0) array.append(',');
                array.append(BERLIN);
            }
            return array.append(']').toString();
        }
    }

    @Test
    public void urlListsRoundedCoordinatesWithDotDecimals() {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try {
            assertEquals("https://api.open-meteo.com/v1/forecast?latitude=52.52,-33.87&longitude=13.41,151.21"
                            + "&current=temperature_2m,weather_code"
                            + "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset"
                            + "&timezone=auto&timeformat=unixtime&forecast_days=1",
                    OpenMeteoWeather.buildUrl(Arrays.asList(BERLIN_PLACE, SYDNEY_PLACE)));
        } finally {
            Locale.setDefault(saved);
        }
    }

    @Test
    public void parsesOnePlace() throws Exception {
        List<Forecast> forecasts = OpenMeteoWeather.parse(BERLIN);
        assertEquals(1, forecasts.size());
        Forecast f = forecasts.get(0);
        assertEquals(3.4f, f.temperature, 0.001f);
        assertEquals("SCATTERED_SHOWERS", f.condition);
        assertEquals(5.1f, f.high, 0.001f);
        assertEquals(-0.7f, f.low, 0.001f);
        assertEquals(Long.valueOf(1765869120L), f.sunriseEpochSeconds);
        assertEquals(Long.valueOf(1765897380L), f.sunsetEpochSeconds);
        assertEquals(3600, f.utcOffsetSeconds);
    }

    @Test
    public void parsesSeveralPlacesInOrder() throws Exception {
        List<Forecast> forecasts = OpenMeteoWeather.parse("[" + BERLIN + "," + TOKYO + "]");
        assertEquals(2, forecasts.size());
        assertEquals(3.4f, forecasts.get(0).temperature, 0.001f);
        assertEquals(9.0f, forecasts.get(1).temperature, 0.001f);
        assertEquals(32400, forecasts.get(1).utcOffsetSeconds);
    }

    @Test
    public void missingSunriseAndSunsetAreNull() throws Exception {
        String polar = BERLIN.replace("\"sunrise\":[1765869120]", "\"sunrise\":[null]")
                .replace("\"sunset\":[1765897380]", "\"sunset\":[]");
        Forecast f = OpenMeteoWeather.parse(polar).get(0);
        assertNull(f.sunriseEpochSeconds);
        assertNull(f.sunsetEpochSeconds);
    }

    @Test
    public void errorAnswerThrows() throws Exception {
        try {
            OpenMeteoWeather.parse("{\"error\":true,\"reason\":\"Latitude must be in range of -90 to 90. Given: 91.0.\"}");
            fail("no exception");
        } catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("Latitude must be in range"));
        }
    }

    @Test
    public void asksOnceForAllPlaces() throws Exception {
        FakeOpenMeteo http = new FakeOpenMeteo();
        Map<String, Forecast> result = new OpenMeteoWeather(http, () -> 0L)
                .fetch(Arrays.asList(BERLIN_PLACE, SYDNEY_PLACE));
        assertEquals(1, http.urls.size());
        assertEquals(2, result.size());
        assertTrue(result.containsKey("52.52,13.41"));
        assertTrue(result.containsKey("-33.87,151.21"));
    }

    @Test
    public void usesTheCacheForThirtyMinutes() throws Exception {
        FakeOpenMeteo http = new FakeOpenMeteo();
        AtomicLong now = new AtomicLong(0L);
        OpenMeteoWeather weather = new OpenMeteoWeather(http, now::get);
        weather.fetch(Collections.singletonList(BERLIN_PLACE));
        now.set(29 * MINUTE);
        weather.fetch(Collections.singletonList(BERLIN_PLACE));
        assertEquals(1, http.urls.size());
        now.set(30 * MINUTE);
        weather.fetch(Collections.singletonList(BERLIN_PLACE));
        assertEquals(2, http.urls.size());
    }

    @Test
    public void asksOnlyForPlacesNotInTheCache() throws Exception {
        FakeOpenMeteo http = new FakeOpenMeteo();
        OpenMeteoWeather weather = new OpenMeteoWeather(http, () -> 0L);
        weather.fetch(Collections.singletonList(BERLIN_PLACE));
        Map<String, Forecast> result = weather.fetch(Arrays.asList(BERLIN_PLACE, SYDNEY_PLACE));
        assertEquals(2, http.urls.size());
        assertTrue(http.urls.get(1).contains("latitude=-33.87&"));
        assertFalse(http.urls.get(1).contains("52.52"));
        assertEquals(2, result.size());
    }

    @Test
    public void placesThatRoundTheSameAreAskedOnce() throws Exception {
        FakeOpenMeteo http = new FakeOpenMeteo();
        Map<String, Forecast> result = new OpenMeteoWeather(http, () -> 0L)
                .fetch(Arrays.asList(new Coordinate(52.5201, 13.4101), new Coordinate(52.5199, 13.4099)));
        assertTrue(http.urls.get(0).contains("latitude=52.52&longitude=13.41&"));
        assertEquals(1, result.size());
    }

    @Test
    public void failsWhenOpenMeteoAnswersFewerPlaces() throws Exception {
        OpenMeteoWeather weather = new OpenMeteoWeather(url -> BERLIN, () -> 0L);
        try {
            weather.fetch(Arrays.asList(BERLIN_PLACE, SYDNEY_PLACE));
            fail("no exception");
        } catch (IOException expected) {
            // The places cannot be matched to the answers, so nothing is cached.
        }
    }
}
