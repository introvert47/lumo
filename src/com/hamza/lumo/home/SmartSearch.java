package com.hamza.lumo.home;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns what you type in the drawer into an action: a calculation, a web address, an email or a
 * phone number. Plain Java with no Android classes, so it can be tested on any computer.
 */
public final class SmartSearch {
    public enum Kind { MATH, LINK, EMAIL, PHONE, CONVERT, SETTING, TIMER }

    public static final class Result {
        public final Kind kind;
        /** Text for the row under the search box. */
        public final String label;
        /** What to copy, open or dial. */
        public final String value;

        Result(Kind kind, String label, String value) {
            this.kind = kind;
            this.label = label;
            this.value = value;
        }
    }

    private static final Pattern PERCENT_OF = Pattern.compile("^([0-9.]+)\\s*%\\s*of\\s*([0-9.]+)$");
    private static final Pattern MATH_CHARS = Pattern.compile("^[0-9+\\-*/^().x\u00D7\u00F7 ]+$");
    private static final Pattern HAS_OPERATOR = Pattern.compile("[0-9)\\s]\\s*[+\\-*/^x\u00D7\u00F7]\\s*[0-9(\\-]");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern LINK = Pattern.compile(
            "^(https?://\\S+|(www\\.)?[a-z0-9-]+(\\.[a-z0-9-]+)*\\.(com|org|net|pk|io|dev|app|edu|gov|co|in|uk|me|ai)(/\\S*)?)$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9][0-9 ()\\-]{5,}[0-9]$");

    private static final Pattern CONVERT = Pattern.compile(
            "^(-?\\d+(?:\\.\\d+)?)\\s*([a-z]+)\\s+(?:to|in)\\s+([a-z]+)$");
    private static final Pattern TIMER = Pattern.compile(
            "^timer\\s+(\\d{1,4})\\s*(s|sec|secs|m|min|mins|h|hr|hrs)$");
    /** unit name, group, size in the group's base unit. */
    private static final Object[][] UNITS = {
            {"mm", 'l', 0.001}, {"cm", 'l', 0.01}, {"m", 'l', 1d}, {"km", 'l', 1000d},
            {"in", 'l', 0.0254}, {"ft", 'l', 0.3048}, {"mi", 'l', 1609.344},
            {"g", 'w', 0.001}, {"kg", 'w', 1d}, {"oz", 'w', 0.028349523125}, {"lb", 'w', 0.45359237},
            {"mb", 'd', 1d}, {"gb", 'd', 1024d}, {"tb", 'd', 1048576d},
            {"c", 't', 0d}, {"f", 't', 0d}};
    /** typed word, Android settings action, row text. */
    private static final String[][] SETTINGS = {
            {"wifi", "android.settings.WIFI_SETTINGS", "Wi-Fi"},
            {"wi-fi", "android.settings.WIFI_SETTINGS", "Wi-Fi"},
            {"bluetooth", "android.settings.BLUETOOTH_SETTINGS", "Bluetooth"},
            {"display", "android.settings.DISPLAY_SETTINGS", "Display"},
            {"sound", "android.settings.SOUND_SETTINGS", "Sound"},
            {"battery", "android.intent.action.POWER_USAGE_SUMMARY", "Battery"},
            {"storage", "android.settings.INTERNAL_STORAGE_SETTINGS", "Storage"},
            {"location", "android.settings.LOCATION_SOURCE_SETTINGS", "Location"},
            {"airplane", "android.settings.AIRPLANE_MODE_SETTINGS", "Airplane mode"},
            {"accessibility", "android.settings.ACCESSIBILITY_SETTINGS", "Accessibility"},
            {"language", "android.settings.LOCALE_SETTINGS", "Language"}};

    private SmartSearch() {}

    private static Object[] unit(String name) {
        for (Object[] u : UNITS) {
            if (u[0].equals(name)) return u;
        }
        return null;
    }

    private static Result convert(Matcher m) {
        Object[] from = unit(m.group(2));
        Object[] to = unit(m.group(3));
        if (from == null || to == null || from == to || !from[1].equals(to[1])) return null;
        double v = Double.parseDouble(m.group(1));
        if ((Character) from[1] == 't') {
            v = "c".equals(from[0]) ? v * 9 / 5 + 32 : (v - 32) * 5 / 9;
        } else {
            v = v * (Double) from[2] / (Double) to[2];
        }
        if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        String number = new BigDecimal(v).round(new MathContext(6)).stripTrailingZeros().toPlainString();
        String text = number + " " + to[0];
        return new Result(Kind.CONVERT, "= " + text + "   (tap to copy)", text);
    }

    /** Returns null when the text is just a normal search. */
    public static Result resolve(String query) {
        if (query == null) return null;
        String q = query.trim();
        if (q.isEmpty() || q.length() > 120) return null;
        String lower = q.toLowerCase(java.util.Locale.ROOT);

        for (String[] s : SETTINGS) {
            if (s[0].equals(lower)) return new Result(Kind.SETTING, "Open " + s[2] + " settings", s[1]);
        }
        Matcher timer = TIMER.matcher(lower);
        if (timer.matches()) {
            char u = timer.group(2).charAt(0);
            int n = Integer.parseInt(timer.group(1));
            int secs = n * (u == 'h' ? 3600 : u == 'm' ? 60 : 1);
            // Android accepts timers from 1 second to 24 hours.
            if (secs < 1 || secs > 86400) return null;
            String unit = u == 'h' ? " h" : u == 'm' ? " min" : " s";
            return new Result(Kind.TIMER, "Start a " + n + unit + " timer", String.valueOf(secs));
        }
        Matcher units = CONVERT.matcher(lower);
        if (units.matches()) return convert(units);
        if (EMAIL.matcher(lower).matches()) {
            return new Result(Kind.EMAIL, "Email " + q, q);
        }
        if (LINK.matcher(lower).matches()) {
            String url = lower.startsWith("http") ? q : "https://" + q;
            return new Result(Kind.LINK, "Open " + q, url);
        }
        // A phone number first, so "0300-1234567" is not read as a subtraction.
        if (PHONE.matcher(q).matches() && digits(q) >= 7
                && (q.startsWith("0") || q.startsWith("+"))) {
            return new Result(Kind.PHONE, "Call " + q, q);
        }
        lower = lower.replaceAll("(?<=\\d),(?=\\d{3}(?!\\d))", ""); // 1,000 -> 1000
        Matcher pct = PERCENT_OF.matcher(lower);
        if (pct.matches()) {
            try {
                double v = Double.parseDouble(pct.group(1)) / 100d * Double.parseDouble(pct.group(2));
                return math(v);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (MATH_CHARS.matcher(lower).matches() && HAS_OPERATOR.matcher(lower).find()) {
            try {
                return math(new Parser(lower).parse());
            } catch (RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    private static Result math(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        String text = new BigDecimal(v).round(new MathContext(10)).stripTrailingZeros().toPlainString();
        return new Result(Kind.MATH, "= " + text + "   (tap to copy)", text);
    }

    private static int digits(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) n++;
        }
        return n;
    }

    /** expression = term {(+|-) term}; term = factor {(*|/) factor}; factor = unary [^ factor] */
    private static final class Parser {
        private final String s;
        private int pos;
        private int depth;

        Parser(String text) {
            s = text.replace('x', '*').replace('\u00D7', '*').replace('\u00F7', '/').replace(" ", "");
        }

        double parse() {
            double v = expression();
            if (pos != s.length()) throw new IllegalArgumentException("leftover");
            return v;
        }

        private boolean eat(char c) {
            if (pos < s.length() && s.charAt(pos) == c) {
                pos++;
                return true;
            }
            return false;
        }

        private double expression() {
            double v = term();
            while (true) {
                if (eat('+')) v += term();
                else if (eat('-')) v -= term();
                else return v;
            }
        }

        private double term() {
            double v = factor();
            while (true) {
                if (eat('*')) v *= factor();
                else if (eat('/')) v /= factor();
                else return v;
            }
        }

        private double factor() {
            if (++depth > 40) throw new IllegalArgumentException("too deep");
            double v;
            if (eat('-')) {
                v = -factor();
            } else if (eat('(')) {
                v = expression();
                if (!eat(')')) throw new IllegalArgumentException("missing )");
                if (eat('^')) v = Math.pow(v, factor());
            } else {
                int start = pos;
                while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) pos++;
                if (start == pos) throw new IllegalArgumentException("number expected");
                v = Double.parseDouble(s.substring(start, pos));
                if (eat('^')) v = Math.pow(v, factor());
            }
            depth--;
            return v;
        }
    }
}
