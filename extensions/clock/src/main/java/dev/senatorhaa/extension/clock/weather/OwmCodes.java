package dev.senatorhaa.extension.clock.weather;

/** Maps OpenWeatherMap condition ids to names of the Clock's weather condition enum. */
public final class OwmCodes {
    /** Condition for ids this table does not know. */
    public static final String FALLBACK = "CLOUDY";

    private OwmCodes() {}

    public static String conditionName(int id) {
        switch (id) {
            case 200: case 201: case 210: case 230: case 231: return "ISOLATED_THUNDERSTORMS";
            case 202: case 211: case 212: case 221: case 232: return "STRONG_THUNDERSTORMS";
            case 300: case 301: case 302: case 310: case 311: case 312: case 313: case 314: case 321:
                return "DRIZZLE";
            case 500: case 520: return "SCATTERED_SHOWERS";
            case 501: case 521: return "SHOWERS_RAIN";
            case 502: case 503: case 504: case 522: case 531: return "HEAVY_RAIN";
            case 511: case 611: case 612: case 613: case 615: return "MIXED_RAIN_HAIL_SLEET";
            case 600: return "FLURRIES";
            case 601: case 621: return "SHOWERS_SNOW";
            case 602: case 622: return "HEAVY_SNOW";
            case 616: return "MIXED_RAIN_SNOW";
            case 620: return "SCATTERED_SNOW_SHOWERS";
            case 701: case 711: case 721: case 731: case 741: case 751: case 761: case 762:
                return "HAZE_FOG_DUST_SMOKE";
            case 771: return "WINDY";
            case 781: return "TORNADO";
            case 800: return "CLEAR";
            case 801: return "MOSTLY_CLEAR";
            case 802: return "PARTLY_CLOUDY";
            case 803: return "MOSTLY_CLOUDY";
            case 804: return "CLOUDY";
            default: return FALLBACK;
        }
    }
}
