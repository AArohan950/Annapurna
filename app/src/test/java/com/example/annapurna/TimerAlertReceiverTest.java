// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.SystemClock;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class TimerAlertReceiverTest {

    private Application app;
    private NotificationManager notificationManager;
    private ShadowNotificationManager shadowNm;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        ThemeHelper.getPrefs(app).edit().clear().commit();
        notificationManager = app.getSystemService(NotificationManager.class);
        notificationManager.cancelAll();
        shadowNm = Shadows.shadowOf(notificationManager);
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
    }

    @Test
    public void ensureNotificationChannel_createsHighImportanceChannel() {
        TimerAlertReceiver.ensureNotificationChannel(app);
        NotificationChannel channel = notificationManager.getNotificationChannel(AnnapurnaApp.CHANNEL_ID_TIMER);
        assertNotNull(channel);
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.getImportance());
    }

    @Test
    public void onReceive_withRecipeId_postsNotificationTargetingDetail() {
        Intent intent = new Intent(app, TimerAlertReceiver.class);
        intent.putExtra(TimerAlertReceiver.EXTRA_RECIPE_ID, 42);
        intent.putExtra(TimerAlertReceiver.EXTRA_RECIPE_NAME, "Dal Tadka");

        new TimerAlertReceiver().onReceive(app, intent);

        assertEquals(1, shadowNm.getAllNotifications().size());
        Notification n = shadowNm.getAllNotifications().get(0);
        String text = n.extras.getString(Notification.EXTRA_TEXT, "");
        assertTrue(text.contains("Dal Tadka"));
        PendingIntent contentIntent = n.contentIntent;
        assertNotNull(contentIntent);
        Intent target = Shadows.shadowOf(contentIntent).getSavedIntent();
        assertNotNull(target.getComponent());
        assertEquals(RecipeDetailActivity.class.getName(), target.getComponent().getClassName());
        assertEquals(42, target.getIntExtra(RecipeDetailActivity.EXTRA_RECIPE_ID, -1));
    }

    @Test
    public void onReceive_withBlankNameAndInvalidId_fallsBackToAppNameAndMain() {
        Intent intent = new Intent(app, TimerAlertReceiver.class);
        intent.putExtra(TimerAlertReceiver.EXTRA_RECIPE_ID, -1);
        intent.putExtra(TimerAlertReceiver.EXTRA_RECIPE_NAME, "   ");

        new TimerAlertReceiver().onReceive(app, intent);

        assertEquals(1, shadowNm.getAllNotifications().size());
        Notification n = shadowNm.getAllNotifications().get(0);
        String text = n.extras.getString(Notification.EXTRA_TEXT, "");
        assertTrue(text.contains(app.getString(R.string.app_name)));
        Intent target = Shadows.shadowOf(n.contentIntent).getSavedIntent();
        assertNotNull(target.getComponent());
        assertEquals(MainActivity.class.getName(), target.getComponent().getClassName());
    }

    @Test
    public void onReceive_withoutPermission_skipsPostingNotification() {
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
        new TimerAlertReceiver().onReceive(app, new Intent(app, TimerAlertReceiver.class));
        assertTrue(shadowNm.getAllNotifications().isEmpty());
    }

    @Test
    public void cancelCountdownAlert_clearsPostedNotification() {
        TimerAlertReceiver.scheduleCountdownAlert(app, SystemClock.elapsedRealtime() + 60_000L, 1, "Poha");
        new TimerAlertReceiver().onReceive(app, new Intent(app, TimerAlertReceiver.class));
        assertEquals(1, shadowNm.getAllNotifications().size());

        TimerAlertReceiver.cancelCountdownAlert(app);
        assertTrue(shadowNm.getAllNotifications().isEmpty());
    }
}
