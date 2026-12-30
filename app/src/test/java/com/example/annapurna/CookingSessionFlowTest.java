// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowSystemClock;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(application = AnnapurnaApp.class, sdk = 35)
public class CookingSessionFlowTest {
    private AnnapurnaApp app;
    private AppDatabase db;
    private int recipeId;

    @Before
    public void setUp() throws Exception {
        app = (AnnapurnaApp) RuntimeEnvironment.getApplication();
        Settings.Global.putInt(app.getContentResolver(), Settings.Global.BOOT_COUNT, 1);
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        db = AppDatabase.getInstance(app);
        RecipeEntity dal = new RecipeEntity("Dal", "Dadi", "Dinner", "");
        dal.setServings(2);
        dal.setIngredients("1 cup dal\nSalt");
        dal.setInstructions("Rinse\nSimmer 2 minutes");
        recipeId = app.getDiskIOExecutor().submit(() -> {
            db.clearAllTables();
            return (int) db.recipeDao().insertRecipe(dal);
        }).get(5, TimeUnit.SECONDS);
    }

    @After
    public void cleanUp() throws Exception {
        app.getSharedPreferences(CookingSessionStore.PREFS, Context.MODE_PRIVATE).edit().clear().commit();
        app.getDiskIOExecutor().submit(db::clearAllTables).get(5, TimeUnit.SECONDS);
    }

    private static void awaitRoom(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        do {
            ShadowLooper.idleMainLooper();
            if (condition.getAsBoolean()) return;
            Thread.sleep(20);
        } while (System.nanoTime() < deadline);
        fail("Room did not finish binding the screen");
    }

    private Intent detailIntent() {
        return new Intent(app, RecipeDetailActivity.class)
                .putExtra(RecipeDetailActivity.EXTRA_RECIPE_ID, recipeId);
    }

    private static RecipeDetailActivity load(ActivityController<RecipeDetailActivity> controller)
            throws InterruptedException {
        RecipeDetailActivity activity = controller.setup().get();
        awaitRoom(() -> ((TextView) activity.findViewById(R.id.txtDetailTitle))
                .getText().toString().equals("Dal"));
        return activity;
    }

    private static CheckBox ingredient(RecipeDetailActivity activity) {
        ViewGroup list = activity.findViewById(R.id.layoutIngredientsContainer);
        return (CheckBox) list.getChildAt(0);
    }

    private static CheckBox firstCheckBox(View view) {
        if (view instanceof CheckBox) return (CheckBox) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                CheckBox box = firstCheckBox(group.getChildAt(i));
                if (box != null) return box;
            }
        }
        return null;
    }

    private static Dialog launchHome(ActivityController<MainActivity> controller) throws Exception {
        MainActivity activity = controller.setup().get();
        RecyclerView list = activity.findViewById(R.id.rvRecipes);
        awaitRoom(() -> list.getAdapter() != null && list.getAdapter().getItemCount() == 1);
        ShadowLooper.idleMainLooper(); return ShadowDialog.getLatestDialog();
    }

    @Test
    public void freshLaunch_resumeRestoresRecipeProgressAndExpiredTimer_thenExitClears() throws Exception {
        try (ActivityController<RecipeDetailActivity> detail =
                     Robolectric.buildActivity(RecipeDetailActivity.class, detailIntent())) {
            RecipeDetailActivity activity = load(detail);
            activity.findViewById(R.id.btnIncreaseServings).performClick();
            activity.findViewById(R.id.btnCookingMode).performClick();
            activity.findViewById(R.id.btnCookingNext).performClick();
            activity.findViewById(R.id.btnCookingIngredients).performClick();
            Dialog sheet = ShadowDialog.getLatestDialog();
            firstCheckBox(sheet.getWindow().getDecorView()).performClick();
            sheet.dismiss();
            activity.findViewById(R.id.btnCookingStepTimer).performClick();
            assertTrue(CookingSessionStore.load(app).timer.isRunning());
        }

        // No saved-instance Bundle is passed to either new screen.
        KitchenFeatureHelpers.savePreferredServings(app, recipeId, 2);
        KitchenFeatureHelpers.saveCheckedIngredients(app, recipeId, java.util.Collections.emptySet());
        ShadowSystemClock.advanceBy(Duration.ofMinutes(3));
        Intent resume;
        try (ActivityController<MainActivity> home = Robolectric.buildActivity(MainActivity.class)) {
            Dialog prompt = launchHome(home);
            assertTrue(prompt.isShowing());
            TextView message = prompt.findViewById(android.R.id.message);
            assertTrue(message.getText().toString().contains(app.getString(R.string.timer_finished_title)));
            prompt.findViewById(android.R.id.button1).performClick();
            ShadowLooper.idleMainLooper();
            resume = Shadows.shadowOf(home.get()).getNextStartedActivity();
            assertEquals(recipeId, resume.getIntExtra(RecipeDetailActivity.EXTRA_RECIPE_ID, -1));
        }
        try (ActivityController<RecipeDetailActivity> detail =
                     Robolectric.buildActivity(RecipeDetailActivity.class, resume)) {
            RecipeDetailActivity activity = load(detail);
            assertEquals(View.VISIBLE, activity.findViewById(R.id.cookingMode).getVisibility());
            assertEquals("Simmer 2 minutes", ((TextView) activity.findViewById(R.id.txtCookingStepBody)).getText().toString());
            assertTrue(ingredient(activity).isChecked());
            assertEquals(3, CookingSessionStore.load(app).servings);
            assertEquals(app.getString(R.string.timer_finished_title),
                    ((TextView) activity.findViewById(R.id.txtCookingTimerDisplay)).getText());
            activity.findViewById(R.id.btnExitCookingMode).performClick();
            assertNull(CookingSessionStore.load(app));
        }
        assertNoPrompt();
    }

    @Test
    public void activityRecreation_restoresRunningCountdownAndBackClears() throws Exception {
        try (ActivityController<RecipeDetailActivity> detail =
                     Robolectric.buildActivity(RecipeDetailActivity.class, detailIntent())) {
            RecipeDetailActivity activity = load(detail);
            ingredient(activity).performClick();
            activity.findViewById(R.id.btnCookingMode).performClick();
            activity.findViewById(R.id.btnCookingNext).performClick();
            activity.findViewById(R.id.btnCookingStepTimer).performClick();
            String id = CookingSessionStore.load(app).id;
            ShadowSystemClock.advanceBy(Duration.ofSeconds(65));
            RecipeDetailActivity recreated = detail.recreate().get();
            awaitRoom(() -> ((TextView) recreated.findViewById(R.id.txtDetailTitle))
                    .getText().toString().equals("Dal"));
            assertEquals(View.VISIBLE, recreated.findViewById(R.id.cookingMode).getVisibility());
            assertEquals(id, CookingSessionStore.load(app).id);
            assertTrue(ingredient(recreated).isChecked());
            TextView display = recreated.findViewById(R.id.txtCookingTimerDisplay);
            assertEquals(app.getString(R.string.timer_countdown_format, 0L, 55L), display.getText());
            recreated.getOnBackPressedDispatcher().onBackPressed();
            assertNull(CookingSessionStore.load(app));
            long countdownAlarms = Shadows.shadowOf(app.getSystemService(AlarmManager.class))
                    .getScheduledAlarms().stream()
                    .filter(alarm -> alarm.getType() == AlarmManager.ELAPSED_REALTIME_WAKEUP).count();
            assertEquals(1L, countdownAlarms);
        }
    }

    @Test
    public void explicitExit_staleBundleCannotReopenSession() throws Exception {
        Bundle saved = new Bundle();
        try (ActivityController<RecipeDetailActivity> detail =
                     Robolectric.buildActivity(RecipeDetailActivity.class, detailIntent())) {
            RecipeDetailActivity activity = load(detail);
            activity.findViewById(R.id.btnCookingMode).performClick();
            detail.saveInstanceState(saved);
            activity.findViewById(R.id.btnExitCookingMode).performClick();
            assertNull(CookingSessionStore.load(app));
        }
        try (ActivityController<RecipeDetailActivity> detail =
                     Robolectric.buildActivity(RecipeDetailActivity.class, detailIntent())) {
            RecipeDetailActivity activity = detail.setup(saved).get();
            awaitRoom(() -> ((TextView) activity.findViewById(R.id.txtDetailTitle))
                    .getText().toString().equals("Dal"));
            assertEquals(View.GONE, activity.findViewById(R.id.cookingMode).getVisibility());
        }
        assertNoPrompt();
    }

    @Test
    public void normalBrowsingDoesNotCreateSession_andDiscardRemovesPrompt() throws Exception {
        assertNoPrompt();
        try (ActivityController<RecipeDetailActivity> detail =
                     Robolectric.buildActivity(RecipeDetailActivity.class, detailIntent())) {
            RecipeDetailActivity activity = load(detail);
            ingredient(activity).performClick();
            assertNull(CookingSessionStore.load(app));
            activity.findViewById(R.id.btnCookingMode).performClick();
        }
        try (ActivityController<MainActivity> home = Robolectric.buildActivity(MainActivity.class)) {
            Dialog prompt = launchHome(home);
            prompt.findViewById(android.R.id.button2).performClick();
            ShadowLooper.idleMainLooper();
            assertNull(CookingSessionStore.load(app));
        }
        assertNoPrompt();
    }

    private void assertNoPrompt() throws Exception {
        try (ActivityController<MainActivity> home = Robolectric.buildActivity(MainActivity.class)) {
            Dialog dialog = launchHome(home);
            assertTrue(dialog == null || !dialog.isShowing());
        }
    }
}
