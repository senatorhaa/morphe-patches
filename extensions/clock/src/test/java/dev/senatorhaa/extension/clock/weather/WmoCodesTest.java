package dev.senatorhaa.extension.clock.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class WmoCodesTest {
    /** The 29 names of the Clock 9.3 weather condition enum. */
    private static final Set<String> CLOCK_CONDITIONS = new HashSet<>(Arrays.asList(
            "UNAVAILABLE", "BLIZZARD", "BLOWING_SNOW", "CLEAR", "CLOUDY", "DRIZZLE", "FLURRIES",
            "HAZE_FOG_DUST_SMOKE", "HEAVY_RAIN", "HEAVY_SNOW", "ICY", "ISOLATED_SCATTERED_THUNDERSTORMS",
            "ISOLATED_THUNDERSTORMS", "MIXED_RAIN_HAIL_SLEET", "MIXED_RAIN_SNOW", "MOSTLY_CLEAR", "MOSTLY_CLOUDY",
            "PARTLY_CLOUDY", "SCATTERED_SHOWERS", "SCATTERED_SNOW_SHOWERS", "SHOWERS_RAIN", "SHOWERS_SNOW",
            "SLEET_HAIL", "STRONG_THUNDERSTORMS", "TORNADO", "TROPICAL_STORM_HURRICANE", "VERY_COLD", "VERY_HOT",
            "WINDY"));

    /** Every code Open-Meteo documents. */
    private static final int[] WMO_CODES = {
            0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99};

    @Test
    public void everyCodeMapsToAVisibleClockCondition() {
        for (int code : WMO_CODES) {
            String name = WmoCodes.conditionName(code);
            assertTrue(code + " -> " + name, CLOCK_CONDITIONS.contains(name));
            // The app hides a weather whose condition is UNAVAILABLE.
            assertNotEquals("code " + code, "UNAVAILABLE", name);
        }
    }

    @Test
    public void skyCodes() {
        assertEquals("CLEAR", WmoCodes.conditionName(0));
        assertEquals("MOSTLY_CLEAR", WmoCodes.conditionName(1));
        assertEquals("PARTLY_CLOUDY", WmoCodes.conditionName(2));
        assertEquals("CLOUDY", WmoCodes.conditionName(3));
    }

    @Test
    public void precipitationCodes() {
        assertEquals("HAZE_FOG_DUST_SMOKE", WmoCodes.conditionName(48));
        assertEquals("DRIZZLE", WmoCodes.conditionName(53));
        assertEquals("HEAVY_RAIN", WmoCodes.conditionName(65));
        assertEquals("HEAVY_SNOW", WmoCodes.conditionName(75));
        assertEquals("ISOLATED_THUNDERSTORMS", WmoCodes.conditionName(95));
        assertEquals("STRONG_THUNDERSTORMS", WmoCodes.conditionName(99));
    }

    @Test
    public void unknownCodesAreCloudy() {
        assertEquals("CLOUDY", WmoCodes.conditionName(42));
        assertEquals("CLOUDY", WmoCodes.conditionName(-1));
        assertEquals(WmoCodes.FALLBACK, WmoCodes.conditionName(100));
    }
}
