// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Formats restore preview summaries and backup / notification diagnostics for
 * transparent user feedback in Settings and Backup flows.
 */
public final class BackupDiagnosticsHelper {

    private BackupDiagnosticsHelper() {
    }

    public static String formatRestorePreview(
            int recipes, int groceryItems, int mealPlans, int pantryItems, int skippedDuplicates) {
        return String.format(Locale.ROOT,
                "Found %d recipes, %d grocery items, %d meal plans, %d pantry items (%d duplicates skipped).",
                Math.max(0, recipes),
                Math.max(0, groceryItems),
                Math.max(0, mealPlans),
                Math.max(0, pantryItems),
                Math.max(0, skippedDuplicates));
    }

    public static boolean hasNotificationPermission(Context context) {
        if (context == null) return false;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
        return ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static String formatReminderStatusLine(
            Context context, long lastBackupMillis, boolean remindersEnabled) {
        String lastText;
        if (lastBackupMillis > 0L) {
            DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault());
            lastText = df.format(new Date(lastBackupMillis));
        } else {
            lastText = "Never";
        }
        String notifText = hasNotificationPermission(context) ? "Allowed" : "Off";
        String remText = remindersEnabled ? "On" : "Off";
        return "Last backup: " + lastText + " | Reminders: " + remText + " | Notifications: " + notifText;
    }
}
