package com.hamza.lumo.theme;

import com.hamza.lumo.mcu.quantize.QuantizerCelebi;
import com.hamza.lumo.mcu.score.Score;

import java.util.List;
import java.util.Map;

/** Picks the single best "seed" colour from wallpaper pixels, the way Android 12 does. */
public final class SeedPicker {
    /** Google blue, used when the wallpaper has no usable colour (e.g. plain grey). */
    public static final int FALLBACK_SEED = 0xFF4285F4;

    private SeedPicker() {}

    /** @param pixels ARGB pixels of a small (about 112px) copy of the wallpaper */
    public static int pick(int[] pixels) {
        if (pixels == null || pixels.length == 0) return FALLBACK_SEED;
        Map<Integer, Integer> quantized = QuantizerCelebi.quantize(pixels, 128);
        List<Integer> ranked = Score.score(quantized, 1);
        return ranked.isEmpty() ? FALLBACK_SEED : ranked.get(0);
    }
}
