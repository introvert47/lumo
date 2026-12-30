package com.hamza.lumo.theme;

import com.hamza.lumo.mcu.dynamiccolor.ColorSpec.SpecVersion;
import com.hamza.lumo.mcu.dynamiccolor.DynamicScheme;
import com.hamza.lumo.mcu.dynamiccolor.DynamicScheme.Platform;
import com.hamza.lumo.mcu.dynamiccolor.MaterialDynamicColors;
import com.hamza.lumo.mcu.hct.Hct;
import com.hamza.lumo.mcu.scheme.SchemeContent;
import com.hamza.lumo.mcu.scheme.SchemeExpressive;
import com.hamza.lumo.mcu.scheme.SchemeFidelity;
import com.hamza.lumo.mcu.scheme.SchemeFruitSalad;
import com.hamza.lumo.mcu.scheme.SchemeMonochrome;
import com.hamza.lumo.mcu.scheme.SchemeNeutral;
import com.hamza.lumo.mcu.scheme.SchemeRainbow;
import com.hamza.lumo.mcu.scheme.SchemeTonalSpot;
import com.hamza.lumo.mcu.scheme.SchemeVibrant;

/**
 * A full Material You colour scheme generated from one seed colour.
 * Pure Java, no Android classes, so it is easy to test.
 */
public final class LumoColors {

    public final int seed;
    public final boolean dark;
    public final String style;
    public final boolean amoled;

    public final int primary, onPrimary, primaryContainer, onPrimaryContainer;
    public final int secondary, onSecondary, secondaryContainer, onSecondaryContainer;
    public final int tertiary, onTertiary, tertiaryContainer, onTertiaryContainer;
    public final int background, onBackground;
    public final int surface, onSurface, surfaceVariant, onSurfaceVariant;
    public final int surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
            surfaceContainerHigh, surfaceContainerHighest;
    public final int outline, outlineVariant;
    public final int inverseSurface, inverseOnSurface, inversePrimary;
    public final int error, onError, errorContainer, onErrorContainer;
    public final int scrim, shadow;

    public LumoColors(int seedArgb, boolean dark) {
        this(seedArgb, dark, "tonal_spot", false);
    }

    public LumoColors(int seedArgb, boolean dark, String style, boolean amoled) {
        this(seedArgb, dark, style, amoled, 0.0, 0, 0, 0);
    }

    /** accent, bg and text are the user's own colours; 0 means "take it from the theme". */
    public LumoColors(int seedArgb, boolean darkMode, String style, boolean amoled,
            double contrast, int accent, int bg, int text) {
        boolean dark = bg != 0 ? luminance(bg) < 0.18 : darkMode;
        this.seed = seedArgb;
        this.dark = dark;
        this.style = style != null ? style : "tonal_spot";
        this.amoled = dark && amoled;

        DynamicScheme s = buildScheme(Hct.fromInt(seedArgb), dark, this.style, contrast);
        MaterialDynamicColors m = new MaterialDynamicColors();

        // The user's background and text, ignoring a text colour that could not be read.
        int base = bg != 0 ? bg : (this.amoled ? 0xFF000000 : m.surface().getArgb(s));
        int ink = text != 0 && contrastRatio(text, base) >= 3.0 ? text
                : bg != 0 ? readableOn(base) : 0;
        boolean custom = bg != 0;

        // An own accent too close to the background is moved toward white or black until it
        // meets WCAG AA (4.5:1) so section headers, links and the floating handle stay legible.
        if (accent != 0) {
            int own = accent, toward = readableOn(base);
            for (int i = 1; i <= 20 && contrastRatio(accent, base) < 4.5; i++) {
                accent = mix(own, toward, i / 20f);
            }
        }

        primary = accent != 0 ? accent : m.primary().getArgb(s);
        onPrimary = accent != 0 ? readableOn(accent) : m.onPrimary().getArgb(s);
        primaryContainer = accent != 0 ? mix(base, accent, 0.30f) : m.primaryContainer().getArgb(s);
        onPrimaryContainer = accent != 0 ? readableOn(primaryContainer) : m.onPrimaryContainer().getArgb(s);
        secondary = m.secondary().getArgb(s);
        onSecondary = m.onSecondary().getArgb(s);
        secondaryContainer = m.secondaryContainer().getArgb(s);
        onSecondaryContainer = m.onSecondaryContainer().getArgb(s);
        tertiary = m.tertiary().getArgb(s);
        onTertiary = m.onTertiary().getArgb(s);
        tertiaryContainer = m.tertiaryContainer().getArgb(s);
        onTertiaryContainer = m.onTertiaryContainer().getArgb(s);

        onBackground = ink != 0 ? ink : m.onBackground().getArgb(s);
        onSurface = ink != 0 ? ink : m.onSurface().getArgb(s);
        surfaceVariant = custom ? mix(base, onSurface, 0.12f) : m.surfaceVariant().getArgb(s);
        int variantInk = ink != 0 ? mix(ink, base, 0.20f) : m.onSurfaceVariant().getArgb(s);
        if (ink != 0 && contrastRatio(variantInk, base) < 4.5) {
            variantInk = contrastRatio(ink, base) >= 4.5 ? ink : readableOn(base);
        }
        onSurfaceVariant = variantInk;

        if (custom) {
            background = surface = surfaceContainerLowest = base;
            surfaceContainerLow = mix(base, onSurface, 0.03f);
            surfaceContainer = mix(base, onSurface, 0.06f);
            surfaceContainerHigh = mix(base, onSurface, 0.09f);
            surfaceContainerHighest = mix(base, onSurface, 0.12f);
        } else if (this.amoled) {
            background = surface = surfaceContainerLowest = 0xFF000000;
            surfaceContainerLow = 0xFF0A0A0A;
            surfaceContainer = 0xFF121212;
            surfaceContainerHigh = 0xFF1A1A1A;
            surfaceContainerHighest = 0xFF222222;
        } else {
            background = m.background().getArgb(s);
            surface = m.surface().getArgb(s);
            surfaceContainerLowest = m.surfaceContainerLowest().getArgb(s);
            surfaceContainerLow = m.surfaceContainerLow().getArgb(s);
            surfaceContainer = m.surfaceContainer().getArgb(s);
            surfaceContainerHigh = m.surfaceContainerHigh().getArgb(s);
            surfaceContainerHighest = m.surfaceContainerHighest().getArgb(s);
        }

        outline = custom ? mix(base, onSurface, 0.50f) : m.outline().getArgb(s);
        outlineVariant = custom ? mix(base, onSurface, 0.25f) : m.outlineVariant().getArgb(s);
        inverseSurface = m.inverseSurface().getArgb(s);
        inverseOnSurface = m.inverseOnSurface().getArgb(s);
        inversePrimary = m.inversePrimary().getArgb(s);
        error = m.error().getArgb(s);
        onError = m.onError().getArgb(s);
        errorContainer = m.errorContainer().getArgb(s);
        onErrorContainer = m.onErrorContainer().getArgb(s);
        scrim = m.scrim().getArgb(s);
        shadow = m.shadow().getArgb(s);
    }

    private static double luminance(int c) {
        double[] v = {((c >> 16) & 255) / 255.0, ((c >> 8) & 255) / 255.0, (c & 255) / 255.0};
        for (int i = 0; i < 3; i++) {
            v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    public static double contrastRatio(int a, int b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    /** Near-black or white, whichever reads better on the given colour. */
    public static int readableOn(int c) {
        return contrastRatio(0xFFFFFFFF, c) >= contrastRatio(0xFF1B1B1F, c) ? 0xFFFFFFFF : 0xFF1B1B1F;
    }

    private static int mix(int a, int b, float t) {
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int x = (a >> shift) & 255, y = (b >> shift) & 255;
            out |= Math.round(x + (y - x) * t) << shift;
        }
        return out;
    }

    private static DynamicScheme buildScheme(Hct hct, boolean dark, String style, double contrast) {
        switch (style) {
            case "vibrant":
                return new SchemeVibrant(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "expressive":
                return new SchemeExpressive(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "neutral":
                return new SchemeNeutral(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "monochrome":
                return new SchemeMonochrome(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "rainbow":
                return new SchemeRainbow(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "fruit_salad":
                return new SchemeFruitSalad(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "fidelity":
                return new SchemeFidelity(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "content":
                return new SchemeContent(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
            case "tonal_spot":
            default:
                return new SchemeTonalSpot(hct, dark, contrast, SpecVersion.SPEC_2021, Platform.PHONE);
        }
    }
}
