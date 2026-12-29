// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.view.KeyEvent;

import java.util.Locale;

/**
 * Pure, hardware decoupled utilities for hands free kitchen UX: proximity wave
 * debouncing, volume button step navigation, idle screen dimming policy, Quick
 * Settings tile labels, ongoing cooking notification formatting, shake to pick
 * dinner detection, and foldable tabletop split preference.
 */
public final class KitchenSensorsAndMotionUtil {

    public enum VolumeStepAction {
        NONE,
        PREV_STEP,
        NEXT_STEP
    }

    private KitchenSensorsAndMotionUtil() {
    }

    /** Maps hardware volume keys to step navigation while Cooking Mode is visible. */
    public static VolumeStepAction resolveVolumeStepAction(int keyCode, boolean cookingModeVisible) {
        if (!cookingModeVisible) return VolumeStepAction.NONE;
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) return VolumeStepAction.NEXT_STEP;
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) return VolumeStepAction.PREV_STEP;
        return VolumeStepAction.NONE;
    }

    /** Determines whether to gently dim the screen after an idle simmering window. */
    public static boolean shouldDimScreen(long idleMillis, long timeoutMillis) {
        return timeoutMillis > 0 && idleMillis >= timeoutMillis;
    }

    /** Clamps window brightness safely within [0.05f, 1.0f] so controls stay legible. */
    public static float clampDimBrightness(float targetBrightness) {
        if (Float.isNaN(targetBrightness)) return 0.15f;
        return Math.max(0.05f, Math.min(1.0f, targetBrightness));
    }

    /** Formats a concise label for an Android Quick Settings tile. */
    public static String formatTileStateLabel(String activeTimerLabel, String todayMealName) {
        if (activeTimerLabel != null && !activeTimerLabel.trim().isEmpty()) {
            return "Timer: " + activeTimerLabel.trim();
        }
        if (todayMealName != null && !todayMealName.trim().isEmpty()) {
            return "Today: " + todayMealName.trim();
        }
        return "Open Annapurna";
    }

    /** Builds ongoing cooking notification body text with optional timer countdown. */
    public static String buildCookingNotificationSummary(
            String recipeName, int stepIndex0Based, int totalSteps, String stepText, long timerSeconds) {
        String title = (recipeName == null || recipeName.trim().isEmpty()) ? "Cooking" : recipeName.trim();
        int safeTotal = Math.max(1, totalSteps);
        int humanStep = Math.max(1, Math.min(safeTotal, stepIndex0Based + 1));
        StringBuilder sb = new StringBuilder();
        sb.append(title).append(" (Step ").append(humanStep).append('/').append(safeTotal).append(')');
        if (timerSeconds > 0) {
            long mins = timerSeconds / 60L;
            long secs = timerSeconds % 60L;
            sb.append(String.format(Locale.ROOT, " | %d:%02d left", mins, secs));
        }
        if (stepText != null && !stepText.trim().isEmpty()) {
            sb.append('\n').append(stepText.trim());
        }
        return sb.toString();
    }

    /** Returns true when a foldable hinge posture favors top media and bottom controls. */
    public static boolean isTabletopSplitPreferred(boolean isSeparatingHinge, boolean horizontalFold) {
        return isSeparatingHinge && horizontalFold;
    }

    /** Debounced proximity wave detector triggering on a near to far hand swipe. */
    public static final class ProximityWaveDetector {
        private final float nearThresholdCm;
        private final long cooldownMillis;
        private boolean wasNear = false;
        private long lastTriggerMillis = -1L;

        public ProximityWaveDetector(float nearThresholdCm, long cooldownMillis) {
            this.nearThresholdCm = Math.max(0.5f, nearThresholdCm);
            this.cooldownMillis = Math.max(200L, cooldownMillis);
        }

        public boolean onDistanceReading(float distanceCm, long nowMillis) {
            boolean isNear = distanceCm < nearThresholdCm;
            boolean triggered = false;
            if (wasNear && !isNear) {
                if (lastTriggerMillis < 0 || (nowMillis - lastTriggerMillis) >= cooldownMillis) {
                    lastTriggerMillis = nowMillis;
                    triggered = true;
                }
            }
            wasNear = isNear;
            return triggered;
        }
    }

    /** Lightweight shake gesture detector with cooldown for random dinner selection. */
    public static final class ShakeDetector {
        private final float thresholdG;
        private final long cooldownMillis;
        private long lastShakeMillis = -1L;

        public ShakeDetector(float thresholdG, long cooldownMillis) {
            this.thresholdG = Math.max(1.5f, thresholdG);
            this.cooldownMillis = Math.max(500L, cooldownMillis);
        }

        public boolean onAcceleration(float x, float y, float z, long nowMillis) {
            float gravity = 9.80665f;
            float gx = x / gravity;
            float gy = y / gravity;
            float gz = z / gravity;
            float gSq = gx * gx + gy * gy + gz * gz;
            if (gSq >= thresholdG * thresholdG) {
                if (lastShakeMillis < 0 || (nowMillis - lastShakeMillis) >= cooldownMillis) {
                    lastShakeMillis = nowMillis;
                    return true;
                }
            }
            return false;
        }
    }
}
