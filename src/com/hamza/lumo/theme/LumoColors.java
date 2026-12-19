package com.hamza.lumo.theme;

import com.hamza.lumo.mcu.dynamiccolor.ColorSpec.SpecVersion;
import com.hamza.lumo.mcu.dynamiccolor.DynamicScheme;
import com.hamza.lumo.mcu.dynamiccolor.DynamicScheme.Platform;
import com.hamza.lumo.mcu.dynamiccolor.MaterialDynamicColors;
import com.hamza.lumo.mcu.hct.Hct;
import com.hamza.lumo.mcu.scheme.SchemeTonalSpot;

/**
 * A full Material You colour scheme (the classic "tonal spot" style used by Pixel phones),
 * generated from one seed colour. Pure Java, no Android classes, so it is easy to test.
 */
public final class LumoColors {

    public final int seed;
    public final boolean dark;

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
        this.seed = seedArgb;
        this.dark = dark;
        DynamicScheme s = new SchemeTonalSpot(
                Hct.fromInt(seedArgb), dark, 0.0, SpecVersion.SPEC_2021, Platform.PHONE);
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
        background = m.background().getArgb(s);
        onBackground = m.onBackground().getArgb(s);
        surface = m.surface().getArgb(s);
        onSurface = m.onSurface().getArgb(s);
        surfaceVariant = m.surfaceVariant().getArgb(s);
        onSurfaceVariant = m.onSurfaceVariant().getArgb(s);
        surfaceContainerLowest = m.surfaceContainerLowest().getArgb(s);
        surfaceContainerLow = m.surfaceContainerLow().getArgb(s);
        surfaceContainer = m.surfaceContainer().getArgb(s);
        surfaceContainerHigh = m.surfaceContainerHigh().getArgb(s);
        surfaceContainerHighest = m.surfaceContainerHighest().getArgb(s);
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
}
