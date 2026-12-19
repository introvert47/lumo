package com.hamza.lumo.motion;

import android.content.Context;
import android.preference.PreferenceManager;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.hamza.lumo.settings.LumoSettingsActivity;

/**
 * Shared motion helpers and animation scale reader for Lumo.
 */
public final class LumoMotion {

    private static final Interpolator EMPHASIZED_DECELERATE =
            new PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f);

    private LumoMotion() {}

    public static float getScale(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                .getFloat(LumoSettingsActivity.KEY_ANIMATION_SCALE, 1.0f);
    }

    public static long duration(Context context, long baseMs) {
        float scale = getScale(context);
        if (scale <= 0f) return 0L;
        return Math.max(1L, Math.round(baseMs * scale));
    }

    public static Interpolator emphasizedDecelerate() {
        return EMPHASIZED_DECELERATE;
    }

    public static void springPress(View view, boolean down) {
        float target = down ? 0.92f : 1.0f;
        float scale = getScale(view.getContext());
        if (scale <= 0f) {
            view.setScaleX(target);
            view.setScaleY(target);
            return;
        }
        SpringAnimation sx = getOrCreateSpring(view, DynamicAnimation.SCALE_X, target);
        SpringAnimation sy = getOrCreateSpring(view, DynamicAnimation.SCALE_Y, target);
        sx.animateToFinalPosition(target);
        sy.animateToFinalPosition(target);
    }

    private static SpringAnimation getOrCreateSpring(
            View view, DynamicAnimation.ViewProperty prop, float target) {
        int key = prop == DynamicAnimation.SCALE_X ? 0x7f0a9901 : 0x7f0a9902;
        Object tag = view.getTag(key);
        SpringAnimation anim;
        if (tag instanceof SpringAnimation) {
            anim = (SpringAnimation) tag;
        } else {
            anim = new SpringAnimation(view, prop, target);
            SpringForce force = new SpringForce(target)
                    .setStiffness(500f)
                    .setDampingRatio(0.8f);
            anim.setSpring(force);
            view.setTag(key, anim);
        }
        return anim;
    }
}
