package com.hamza.lumo.update;

/** Compares release tags such as "v0.3.1" or "0.6.1". */
public final class Version {
    private Version() {}

    public static boolean isNewer(String candidate, String current) {
        int[] a = parts(candidate);
        int[] b = parts(current);
        for (int i = 0; i < 3; i++) {
            if (a[i] != b[i]) return a[i] > b[i];
        }
        return false;
    }

    private static int[] parts(String version) {
        int[] out = new int[3];
        String[] split = version.trim().replaceFirst("^[vV]", "").split("\\.");
        for (int i = 0; i < 3 && i < split.length; i++) {
            String digits = split[i].replaceFirst("\\D.*$", "");
            if (!digits.isEmpty() && digits.length() < 9) out[i] = Integer.parseInt(digits);
        }
        return out;
    }
}
