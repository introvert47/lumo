package com.hamza.lumo.theme;

import com.hamza.lumo.mcu.dynamiccolor.ColorSpec.SpecVersion;
import com.hamza.lumo.mcu.dynamiccolor.DynamicScheme;
import com.hamza.lumo.mcu.dynamiccolor.DynamicScheme.Platform;
import com.hamza.lumo.mcu.dynamiccolor.MaterialDynamicColors;
import com.hamza.lumo.mcu.hct.Hct;
import com.hamza.lumo.mcu.scheme.SchemeExpressive;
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
        this.seed = seedArgb;
        this.dark = dark;
        this.style = style != null ? style : "tonal_spot";
        this.amoled = dark && amoled;

        DynamicScheme s = buildScheme(Hct.fromInt(seedArgb), dark, this.style);
        MaterialDynamicColors m = new MaterialDynamicColors();

        primary = m.primary().getArgb(s);
        onPrimary = m.onPrimary().getArgb(s);
        primaryContainer = m.primaryContainer().getArgb(s);
        onPrimaryContainer = m.onPrimaryContainer().getArgb(s);
        secondary = m.secondary().getArgb(s);
        onSecondary = m.onSecondary().getArgb(s);
        secondaryContainer = m.secondaryContainer().getArgb(s);
        onSecondaryContainer = m.onSecondaryContainer().getArgb(s);
        tertiary = m.tertiary().getArgb(s);
        onTertiary = m.onTertiary().getArgb(s);
        tertiaryContainer = m.tertiaryContainer().getArgb(s);
        onTertiaryContainer = m.onTertiaryContainer().getArgb(s);

        onBackground = m.onBackground().getArgb(s);
        onSurface = m.onSurface().getArgb(s);
        surfaceVariant = m.surfaceVariant().getArgb(s);
        onSurfaceVariant = m.onSurfaceVariant().getArgb(s);

        if (this.amoled) {
            background = 0xFF000000;
            surface = 0xFF000000;
            surfaceContainerLowest = 0xFF000000;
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

        outline = m.outline().getArgb(s);
        outlineVariant = m.outlineVariant().getArgb(s);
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

    private static DynamicScheme buildScheme(Hct hct, boolean dark, String style) {
        switch (style) {
            case "vibrant":
                return new SchemeVibrant(hct, dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
            case "expressive":
                return new SchemeExpressive(hct, dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
            case "neutral":
                return new SchemeNeutral(hct, dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
            case "monochrome":
                return new SchemeMonochrome(hct, dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
            case "rainbow":
                return new SchemeRainbow(hct, dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
            case "fruit_salad":
                return new SchemeFruitSalad(hct, dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
            case "tonal_spot":
            default:
                return new SchemeTonalSpot(hct, dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
        }
    }
}
