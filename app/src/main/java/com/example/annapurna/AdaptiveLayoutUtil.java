// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.res.Configuration;

/**
 * Helper utility for determining Android Window Size Classes (COMPACT, MEDIUM, EXPANDED)
 * to support adaptive layouts across phones, foldables, tablets, and desktop environments.
 */
public final class AdaptiveLayoutUtil {

    public enum WindowSizeClass {
        COMPACT,
        MEDIUM,
        EXPANDED
    }

    private AdaptiveLayoutUtil() {
    }

    public static WindowSizeClass getWidthSizeClass(Context context) {
        if (context == null) return WindowSizeClass.COMPACT;
        Configuration config = context.getResources().getConfiguration();
        int widthDp = config.screenWidthDp;
        if (widthDp >= 840) {
            return WindowSizeClass.EXPANDED;
        } else if (widthDp >= 600) {
            return WindowSizeClass.MEDIUM;
        } else {
            return WindowSizeClass.COMPACT;
        }
    }

    public static boolean isMultiPaneSupported(Context context) {
        return getWidthSizeClass(context) != WindowSizeClass.COMPACT;
    }
}
