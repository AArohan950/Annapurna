// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Alarms do not survive a reboot or clock shifts, so reschedule daily checks safely. */
public class PantryExpiryBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            PantryExpiryNotifier.schedulePeriodicCheck(context);
            BackupReminderReceiver.schedule(context);
        }
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            CookingSessionStore.Session session = CookingSessionStore.load(context);
            if (session != null && session.timer.isRunning() && session.timer.isCountdownMode()) {
                long remainingSec = session.timer.getCountdownRemainingSeconds();
                if (remainingSec <= 0) {
                    Intent alertIntent = new Intent(context, TimerAlertReceiver.class);
                    alertIntent.putExtra(TimerAlertReceiver.EXTRA_RECIPE_ID, session.recipeId);
                    alertIntent.putExtra(TimerAlertReceiver.EXTRA_RECIPE_NAME, session.recipeName);
                    context.sendBroadcast(alertIntent);
                } else {
                    long triggerMs = android.os.SystemClock.elapsedRealtime() + (remainingSec * 1000L);
                    TimerAlertReceiver.scheduleCountdownAlert(context, triggerMs, session.recipeId, session.recipeName);
                }
            }
        }
    }
}
