package com.hamza.lumo.home;

import java.util.Locale;

/** How well an app name matches what was typed. Lower is better. Plain Java, see tools/AppMatchTest. */
public final class AppMatch {
    public static final int NONE = 100;

    private AppMatch() {}

    /**
     * 0 name starts with the query, 1 a later word does (the caller's matcher said so),
     * 2 initials ("yt" for YouTube), 3 inside the name, 4 one typo, NONE no match.
     */
    public static int score(String title, String query, boolean wordPrefix) {
        String t = title.toLowerCase(Locale.ROOT);
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return NONE;
        if (t.startsWith(q)) return 0;
        if (wordPrefix) return 1;
        if (q.length() < 2) return NONE;
        StringBuilder initials = new StringBuilder();
        for (int i = 0; i < title.length(); i++) {
            char c = title.charAt(i);
            if (Character.isLetterOrDigit(c) && (i == 0 || title.charAt(i - 1) == ' '
                    || (Character.isUpperCase(c) && Character.isLowerCase(title.charAt(i - 1))))) {
                initials.append(Character.toLowerCase(c));
            }
        }
        if (initials.toString().startsWith(q)) return 2;
        if (q.length() >= 3 && t.contains(q)) return 3;
        // One wrong, missing, extra or swapped letter. Only for longer words, to avoid noise.
        if (q.length() >= 4) {
            for (int len = q.length() - 1; len <= q.length() + 1; len++) {
                if (len <= t.length() && oneEdit(q, t.substring(0, len))) return 4;
            }
        }
        return NONE;
    }

    private static boolean oneEdit(String a, String b) {
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) i++;
        if (a.length() == b.length()) {
            if (i == a.length()) return true;
            if (a.substring(i + 1).equals(b.substring(i + 1))) return true;
            return i + 1 < a.length() && a.charAt(i) == b.charAt(i + 1) && a.charAt(i + 1) == b.charAt(i)
                    && a.substring(i + 2).equals(b.substring(i + 2));
        }
        return a.length() > b.length() ? a.substring(i + 1).equals(b.substring(i))
                : a.substring(i).equals(b.substring(i + 1));
    }
}
