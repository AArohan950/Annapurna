// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.AlarmManager;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import com.example.annapurna.CookingSessionStore.Session;
import com.example.annapurna.CookingSessionStore.Time;
import com.example.annapurna.CookingTimerController.TimerState;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowContextImpl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class CookingSessionStoreTest {
    private static final long WALL = 1_750_000_000_000L;
    private static final Time START = new Time(WALL, 80_000L, 4);
    private final TimerState timer = new TimerState();
    private final RecipeEntity recipe = new RecipeEntity("Dal", "Dadi", "Dinner", "");
    private final Set<Integer> checked = new HashSet<>(Arrays.asList(0, 2));
    private Application app;
    private SharedPreferences prefs;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        prefs = app.getSharedPreferences(CookingSessionStore.PREFS, Context.MODE_PRIVATE);
        prefs.edit().clear().commit();
        recipe.setId(42);
        recipe.setIngredients("1 cup dal\nSalt\nOil");
        recipe.setInstructions("Rinse\nSimmer\nServe");
    }

    private String save(String owner, Time now) {
        return CookingSessionStore.save(app, owner, recipe, 1, 6, true, false, checked, timer, now);
    }

    @Test
    public void saveAndReload_restoresCompleteSnapshotWithoutLiveObjects() {
        assertNull(CookingSessionStore.load(app, START));
        timer.startCountdown(2, START.elapsed);
        String id = save(null, START);
        // Drain pending writes, then drop Android's process-local preferences cache.
        assertTrue(prefs.edit().commit());
        ShadowContextImpl.reset();
        assertNotSame(prefs, app.getSharedPreferences(CookingSessionStore.PREFS, Context.MODE_PRIVATE));
        checked.clear();
        timer.reset();
        Session restored = CookingSessionStore.load(app, new Time(WALL + 65_000, 145_000, 4));
        assertNotNull(restored);
        assertEquals(id, restored.id);
        assertEquals(42, restored.recipeId);
        assertTrue(restored.matches(recipe));
        assertEquals(1, restored.step);
        assertEquals(6, restored.servings);
        assertTrue(restored.metric);
        assertFalse(restored.keepScreenOn);
        assertEquals(new HashSet<>(Arrays.asList(0, 2)), restored.checked);
        assertTrue(restored.timer.isRunning());
        assertEquals(55, restored.timer.getCountdownRemainingSeconds());
        recipe.setInstructions("New instructions");
        assertFalse(restored.matches(recipe));
    }

    @Test
    public void sameBoot_clockChangeAndRepeatedSavesKeepExactDeadline() {
        timer.startCountdown(1, START.elapsed);
        String id = save(null, new Time(WALL + 650, START.elapsed + 650, 4));
        Time next = new Time(WALL + 86_400_000, START.elapsed + 30_900, 4);
        Session restored = CookingSessionStore.load(app, next);
        assertEquals(30, restored.timer.getCountdownRemainingSeconds());
        CookingSessionStore.save(app, id, recipe, 2, 6, true, false, checked, restored.timer, next);
        assertEquals(1, CookingSessionStore.load(app,
                new Time(WALL, START.elapsed + 59_999, 4)).timer.getCountdownRemainingSeconds());
        assertTrue(CookingSessionStore.load(app,
                new Time(WALL, START.elapsed + 60_000, 4)).timer.isFinished());
    }

    @Test
    public void reboot_usesEpochEvenWhenNewUptimeIsGreaterThenMarksExpiry() {
        timer.startCountdown(5, START.elapsed);
        save(null, START);
        Session running = CookingSessionStore.load(app, new Time(WALL + 120_000, 95_000, 5));
        assertEquals(180, running.timer.getCountdownRemainingSeconds());
        Time later = new Time(WALL + 300_100, 1_000, 6);
        Session expired = CookingSessionStore.load(app, later);
        assertTrue(expired.timer.isFinished());
        assertFalse(expired.timer.isRunning());
        assertEquals(0, expired.timer.getCountdownRemainingSeconds());
        CookingSessionStore.save(app, expired.id, recipe, 2, 6, true, false, checked, expired.timer, later);
        assertTrue(CookingSessionStore.load(app, later).timer.isFinished());
    }

    @Test
    public void reboot_clockRollbackNeverIncreasesCountdown() {
        timer.startCountdown(2, START.elapsed);
        save(null, new Time(WALL + 32_000, START.elapsed + 32_000, 4));
        assertEquals(88, CookingSessionStore.load(app,
                new Time(WALL - 60_000, 100, 5)).timer.getCountdownRemainingSeconds());
    }

    @Test
    public void pausedCountdownAndRunningStopwatchSurviveRestart() {
        timer.startCountdown(1, START.elapsed);
        timer.pause();
        save(null, START);
        Time later = new Time(WALL + 125_000, 100, 5);
        TimerState paused = CookingSessionStore.load(app, later).timer;
        assertFalse(paused.isRunning());
        assertEquals(60, paused.getCountdownRemainingSeconds());
        timer.reset();
        timer.start(START.elapsed);
        save(null, START);
        TimerState stopwatch = CookingSessionStore.load(app, later).timer;
        assertTrue(stopwatch.isRunning());
        assertEquals(125, stopwatch.getSecondsElapsed());
    }

    @Test
    public void clear_rejectsLateSaveAndDoesNotClearReplacement() {
        String id = save(null, START);
        CookingSessionStore.clear(app, id);
        assertNull(save(id, START));
        assertNull(CookingSessionStore.load(app, START));
        String replacement = save(null, START);
        CookingSessionStore.clear(app, id);
        assertEquals(replacement, CookingSessionStore.load(app, START).id);
    }

    @Test
    public void corruptAndOldSnapshotsAreDiscarded() {
        save(null, START);
        prefs.edit().putString("recipe", "bad").apply();
        assertNull(CookingSessionStore.load(app, START));
        assertTrue(prefs.getAll().isEmpty());
        save(null, START);
        prefs.edit().putInt("version", 0).apply();
        assertNull(CookingSessionStore.load(app, START));
        save(null, START);
        prefs.edit().putLong("remaining", Long.MAX_VALUE).apply();
        assertNull(CookingSessionStore.load(app, START));
    }

    @Test
    public void bootRearmsOnlyOneAlertAndClearingCancelsIt() {
        Time now = Time.now(app);
        timer.startCountdown(3, now.elapsed);
        String id = save(null, now);
        PantryExpiryBootReceiver receiver = new PantryExpiryBootReceiver();
        Intent reboot = new Intent(Intent.ACTION_BOOT_COMPLETED);
        receiver.onReceive(app, reboot);
        receiver.onReceive(app, reboot);
        AlarmManager alarms = app.getSystemService(AlarmManager.class);
        assertEquals(1, Shadows.shadowOf(alarms).getScheduledAlarms().stream()
                .filter(a -> a.getType() == AlarmManager.ELAPSED_REALTIME_WAKEUP).count());
        CookingSessionStore.clear(app, id);
        assertTrue(Shadows.shadowOf(alarms).getScheduledAlarms().stream()
                .noneMatch(a -> a.getType() == AlarmManager.ELAPSED_REALTIME_WAKEUP));
    }
}
