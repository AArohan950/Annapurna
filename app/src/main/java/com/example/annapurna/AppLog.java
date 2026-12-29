// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.util.Log;

/**
 * Lightweight debug-aware logger avoiding silent exception swallowing while
 * staying safe inside plain JVM unit tests where {@link Log} is not mocked.
 */
public final class AppLog {

    private static final String PREFIX = "Annapurna/";

    private AppLog() {
    }

    public static void warn(String tag, String message, Throwable throwable) {
        try {
            Log.w(PREFIX + safeTag(tag), message != null ? message : "", throwable);
        } catch (Throwable ignored) {
            // Safe no-op in unmocked JVM unit test environments.
        }
    }

    public static void warn(String tag, String message) {
        warn(tag, message, null);
    }

    private static String safeTag(String tag) {
        return (tag == null || tag.trim().isEmpty()) ? "App" : tag.trim();
    }
}
