package com.hamza.lumo.weather;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.android.launcher3.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Current weather from Open-Meteo. It needs no account, no key and no location permission:
 * the user picks a city in Settings and we keep its coordinates.
 */
public final class LumoWeather {
    public static final String KEY_CITY = "pref_weather_city";
    public static final String KEY_LAT = "pref_weather_lat";
    public static final String KEY_LON = "pref_weather_lon";
    public static final String KEY_UNIT = "pref_weather_unit"; // "c" or "f"
    private static final String KEY_TEMP = "pref_weather_temp";
    private static final String KEY_CODE = "pref_weather_code";
    private static final String KEY_DAY = "pref_weather_day";
    private static final String KEY_TIME = "pref_weather_time";
    private static final String KEY_HI = "pref_weather_hi";
    private static final String KEY_LO = "pref_weather_lo";
    private static final String KEY_RISE = "pref_weather_rise";
    private static final String KEY_SET = "pref_weather_set";
    private static final long STALE_MS = 30 * 60 * 1000L;

    private static volatile boolean sFetching;
    private static long sLastAttempt;

    private LumoWeather() {}

    public static final class City {
        public final String name;
        public final String detail;
        public final double lat;
        public final double lon;
        City(String name, String detail, double lat, double lon) {
            this.name = name;
            this.detail = detail;
            this.lat = lat;
            this.lon = lon;
        }
        @Override
        public String toString() {
            return detail.isEmpty() ? name : name + ", " + detail;
        }
    }

    public static final class Data {
        public final float tempC;
        public final int code;
        public final boolean day;
        public final float hiC;
        public final float loC;
        public final String sunrise;
        public final String sunset;
        Data(float tempC, int code, boolean day, float hiC, float loC, String sunrise, String sunset) {
            this.tempC = tempC;
            this.code = code;
            this.day = day;
            this.hiC = hiC;
            this.loC = loC;
            this.sunrise = sunrise;
            this.sunset = sunset;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c.getApplicationContext());
    }

    public static boolean hasCity(Context c) {
        return !prefs(c).getString(KEY_CITY, "").isEmpty();
    }

    public static String cityName(Context c) {
        return prefs(c).getString(KEY_CITY, "");
    }

    public static void setCity(Context c, City city) {
        prefs(c).edit().putString(KEY_CITY, city.name)
                .putString(KEY_LAT, Double.toString(city.lat))
                .putString(KEY_LON, Double.toString(city.lon))
                .remove(KEY_TIME).apply();
        sLastAttempt = 0; // A new city must not wait for the retry delay.
    }

    public static boolean isFahrenheit(Context c) {
        return "f".equals(prefs(c).getString(KEY_UNIT, "c"));
    }

    /** Last weather we fetched, or null if there is none yet. */
    public static Data cached(Context c) {
        SharedPreferences p = prefs(c);
        if (!hasCity(c) || p.getLong(KEY_TIME, 0) == 0) return null;
        return new Data(p.getFloat(KEY_TEMP, 0f), p.getInt(KEY_CODE, 0), p.getBoolean(KEY_DAY, true),
                p.getFloat(KEY_HI, 0f), p.getFloat(KEY_LO, 0f),
                p.getString(KEY_RISE, "--:--"), p.getString(KEY_SET, "--:--"));
    }

    public static String tempText(Context c, Data d) {
        float t = isFahrenheit(c) ? d.tempC * 9f / 5f + 32f : d.tempC;
        return Math.round(t) + "\u00B0";
    }

    public static String label(int code) {
        if (code == 0) return "Clear";
        if (code == 1) return "Mostly clear";
        if (code == 2) return "Partly cloudy";
        if (code == 3) return "Cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 57) return "Drizzle";
        if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) return "Rain";
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return "Snow";
        if (code >= 95) return "Thunderstorm";
        return "Cloudy";
    }

    public static int iconRes(int code, boolean day) {
        if (code == 0 || code == 1) return day ? R.drawable.w_sunny : R.drawable.w_night;
        if (code == 45 || code == 48) return R.drawable.w_fog;
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return R.drawable.w_rain;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return R.drawable.w_snow;
        if (code >= 95) return R.drawable.w_thunder;
        return R.drawable.w_cloud;
    }

    /** Fetches new weather in the background if the saved one is older than 30 minutes. */
    public static synchronized void refreshIfStale(final Context context, final Runnable onUpdated) {
        final Context app = context.getApplicationContext();
        final SharedPreferences p = prefs(app);
        if (!hasCity(app) || sFetching) return;
        if (System.currentTimeMillis() - p.getLong(KEY_TIME, 0) < STALE_MS) return;
        // With no network the saved value stays old, so wait a while before trying again.
        long now = android.os.SystemClock.elapsedRealtime();
        if (sLastAttempt != 0 && now - sLastAttempt < 2 * 60 * 1000L) return;
        sLastAttempt = now;
        sFetching = true;
        final String lat = p.getString(KEY_LAT, "0");
        final String lon = p.getString(KEY_LON, "0");
        try {
            Double.parseDouble(lat);
            Double.parseDouble(lon);
        } catch (NumberFormatException e) {
            sFetching = false;
            return;
        }
        new Thread(() -> {
            try {
                String url = "https://api.open-meteo.com/v1/forecast?latitude="
                        + URLEncoder.encode(lat, "UTF-8") + "&longitude=" + URLEncoder.encode(lon, "UTF-8")
                        + "&current=temperature_2m,weather_code,is_day"
                        + "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset"
                        + "&forecast_days=1&timezone=auto";
                JSONObject root = new JSONObject(get(url));
                JSONObject cur = root.getJSONObject("current");
                JSONObject daily = root.optJSONObject("daily");
                if (!lat.equals(p.getString(KEY_LAT, "0")) || !lon.equals(p.getString(KEY_LON, "0"))) {
                    // The city changed while we were fetching: drop this answer and redraw,
                    // which starts a fetch for the new city.
                    sLastAttempt = 0;
                    if (onUpdated != null) onUpdated.run();
                    return;
                }
                if (daily != null) {
                    p.edit().putFloat(KEY_HI, (float) daily.getJSONArray("temperature_2m_max").getDouble(0))
                            .putFloat(KEY_LO, (float) daily.getJSONArray("temperature_2m_min").getDouble(0))
                            .putString(KEY_RISE, timePart(daily.getJSONArray("sunrise").getString(0)))
                            .putString(KEY_SET, timePart(daily.getJSONArray("sunset").getString(0)))
                            .apply();
                }
                p.edit().putFloat(KEY_TEMP, (float) cur.getDouble("temperature_2m"))
                        .putInt(KEY_CODE, cur.getInt("weather_code"))
                        .putBoolean(KEY_DAY, cur.getInt("is_day") == 1)
                        .putLong(KEY_TIME, System.currentTimeMillis()).apply();
                if (onUpdated != null) onUpdated.run();
            } catch (Exception ignored) {
                // No network: keep showing the last value.
            } finally {
                sFetching = false;
            }
        }).start();
    }

    private static String timePart(String iso) {
        int t = iso.indexOf('T');
        return t >= 0 ? iso.substring(t + 1) : iso;
    }

    /** Blocking. Call from a background thread. */
    public static List<City> search(String query) throws Exception {
        String url = "https://geocoding-api.open-meteo.com/v1/search?count=5&language=en&format=json&name="
                + URLEncoder.encode(query, "UTF-8");
        JSONObject json = new JSONObject(get(url));
        List<City> out = new ArrayList<>();
        JSONArray results = json.optJSONArray("results");
        if (results == null) return out;
        for (int i = 0; i < results.length(); i++) {
            JSONObject r = results.getJSONObject(i);
            String admin = r.optString("admin1", "");
            String country = r.optString("country", "");
            String detail = admin.isEmpty() ? country : (country.isEmpty() ? admin : admin + ", " + country);
            out.add(new City(r.getString("name"), detail, r.getDouble("latitude"), r.getDouble("longitude")));
        }
        return out;
    }

    private static String get(String address) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(address).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }
}
