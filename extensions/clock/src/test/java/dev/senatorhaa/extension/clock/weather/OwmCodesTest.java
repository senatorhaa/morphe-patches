package dev.senatorhaa.extension.clock.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OwmCodesTest {
    /** Every condition id OpenWeatherMap documents. */
    private static final int[] OWM_IDS = {
            200, 201, 202, 210, 211, 212, 221, 230, 231, 232,
            300, 301, 302, 310, 311, 312, 313, 314, 321,
            500, 501, 502, 503, 504, 511, 520, 521, 522, 531,
            600, 601, 602, 611, 612, 613, 615, 616, 620, 621, 622,
            701, 711, 721, 731, 741, 751, 761, 762, 771, 781,
            800, 801, 802, 803, 804};

    @Test
    public void everyDocumentedIdMapsToAVisibleClockCondition() {
        for (int id : OWM_IDS) {
            String name = OwmCodes.conditionName(id);
            assertTrue(id + " -> " + name, WmoCodesTest.CLOCK_CONDITIONS.contains(name));
            assertNotEquals("id " + id, "UNAVAILABLE", name);
        }
    }

    @Test
    public void mapsSkyConditions() {
        assertEquals("CLEAR", OwmCodes.conditionName(800));
        assertEquals("MOSTLY_CLEAR", OwmCodes.conditionName(801));
        assertEquals("PARTLY_CLOUDY", OwmCodes.conditionName(802));
        assertEquals("MOSTLY_CLOUDY", OwmCodes.conditionName(803));
        assertEquals("CLOUDY", OwmCodes.conditionName(804));
    }

    @Test
    public void mapsPrecipitation() {
        assertEquals("DRIZZLE", OwmCodes.conditionName(301));
        assertEquals("SCATTERED_SHOWERS", OwmCodes.conditionName(500));
        assertEquals("SHOWERS_RAIN", OwmCodes.conditionName(501));
        assertEquals("HEAVY_RAIN", OwmCodes.conditionName(503));
        assertEquals("MIXED_RAIN_HAIL_SLEET", OwmCodes.conditionName(511));
        assertEquals("FLURRIES", OwmCodes.conditionName(600));
        assertEquals("HEAVY_SNOW", OwmCodes.conditionName(602));
        assertEquals("MIXED_RAIN_SNOW", OwmCodes.conditionName(616));
    }

    @Test
    public void mapsStormsAndAtmosphere() {
        assertEquals("ISOLATED_THUNDERSTORMS", OwmCodes.conditionName(210));
        assertEquals("STRONG_THUNDERSTORMS", OwmCodes.conditionName(212));
        assertEquals("HAZE_FOG_DUST_SMOKE", OwmCodes.conditionName(741));
        assertEquals("WINDY", OwmCodes.conditionName(771));
        assertEquals("TORNADO", OwmCodes.conditionName(781));
    }

    @Test
    public void unknownIdsFallBackToCloudy() {
        assertEquals(OwmCodes.FALLBACK, OwmCodes.conditionName(0));
        assertEquals(OwmCodes.FALLBACK, OwmCodes.conditionName(999));
        assertEquals("CLOUDY", OwmCodes.conditionName(-1));
    }
}
