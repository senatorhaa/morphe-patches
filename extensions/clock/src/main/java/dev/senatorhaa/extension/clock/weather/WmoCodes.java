package dev.senatorhaa.extension.clock.weather;

/** Maps WMO weather codes, as Open-Meteo reports them, to names of the Clock's weather condition enum. */
public final class WmoCodes {
    /** Condition for codes this table does not know. */
    public static final String FALLBACK = "CLOUDY";

    private WmoCodes() {}

    public static String conditionName(int wmoCode) {
        switch (wmoCode) {
            case 0: return "CLEAR";
            case 1: return "MOSTLY_CLEAR";
            case 2: return "PARTLY_CLOUDY";
            case 3: return "CLOUDY";
            case 45: case 48: return "HAZE_FOG_DUST_SMOKE";
            case 51: case 53: case 55: return "DRIZZLE";
            case 56: case 57: return "ICY";
            case 61: case 80: return "SCATTERED_SHOWERS";
            case 63: case 81: return "SHOWERS_RAIN";
            case 65: case 82: return "HEAVY_RAIN";
            case 66: case 67: return "MIXED_RAIN_HAIL_SLEET";
            case 71: case 77: return "FLURRIES";
            case 73: return "SHOWERS_SNOW";
            case 75: case 86: return "HEAVY_SNOW";
            case 85: return "SCATTERED_SNOW_SHOWERS";
            case 95: return "ISOLATED_THUNDERSTORMS";
            case 96: case 99: return "STRONG_THUNDERSTORMS";
            default: return FALLBACK;
        }
    }
}
