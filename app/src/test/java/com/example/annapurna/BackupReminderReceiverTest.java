// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowNotificationManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class BackupReminderReceiverTest {

    private Application app;
    private NotificationManager nm;
    private ShadowNotificationManager shadowNm;
    private ShadowAlarmManager shadowAlarmManager;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        ThemeHelper.getPrefs(app).edit().clear().commit();
        nm = app.getSystemService(NotificationManager.class);
        nm.cancelAll();
        shadowNm = Shadows.shadowOf(nm);
        shadowAlarmManager = Shadows.shadowOf(app.getSystemService(AlarmManager.class));
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
    }

    @Test
    public void ensureNotificationChannel_createsDefaultImportanceChannel() {
        BackupReminderReceiver.ensureNotificationChannel(app);
        NotificationChannel channel = nm.getNotificationChannel(BackupReminderReceiver.CHANNEL_ID);
        assertNotNull(channel);
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.getImportance());
    }

    @Test
    public void schedule_whenDisabled_doesNotArmAlarm() {
        BackupReminderHelper.setEnabled(app, false);
        BackupReminderReceiver.schedule(app);
        assertNull(shadowAlarmManager.getNextScheduledAlarm());
    }

    @Test
    public void schedule_whenEnabled_armsFutureAlarm() {
        BackupReminderHelper.setEnabled(app, true);
        BackupReminderReceiver.schedule(app);
        assertNotNull(shadowAlarmManager.getNextScheduledAlarm());
    }

    @Test
    public void showNotification_postsReminderTargetingSettings() {
        BackupReminderReceiver.showNotification(app);
        assertEquals(1, shadowNm.getAllNotifications().size());
        Intent target = Shadows.shadowOf(shadowNm.getAllNotifications().get(0).contentIntent).getSavedIntent();
        assertNotNull(target.getComponent());
        assertEquals(SettingsActivity.class.getName(), target.getComponent().getClassName());
    }

    @Test
    public void onReceive_whenNotDue_doesNotPostNotification() {
        BackupReminderHelper.setEnabled(app, true);
        new BackupReminderReceiver().onReceive(app, new Intent(app, BackupReminderReceiver.class));
        assertTrue(shadowNm.getAllNotifications().isEmpty());
    }
}
