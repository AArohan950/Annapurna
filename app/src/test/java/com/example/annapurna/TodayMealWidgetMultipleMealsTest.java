// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.robolectric.Shadows.shadowOf;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAppWidgetManager;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(application = TodayMealWidgetProviderTest.WidgetApp.class, sdk = 35)
public class TodayMealWidgetMultipleMealsTest {

    private static MealPlanEntity meal(String type, int recipeId, String name) {
        return new MealPlanEntity("Monday", type, recipeId, name);
    }

    @Test
    public void groupingRetainsAllNamesInOrderAndIgnoresUnknownSlots() {
        TodayMealWidgetProviderTest.WidgetApp app =
                (TodayMealWidgetProviderTest.WidgetApp) RuntimeEnvironment.getApplication();
        List<List<MealPlanEntity>> slots = TodayMealWidgetProvider.groupMeals(Arrays.asList(
                meal("Lunch", 1, "Rice"), meal("Breakfast", 2, "Idli"),
                meal("lunch", 3, "Dal"), meal("Dinner", 4, "Soup"),
                meal("Unknown", 5, "Ignore"), meal("LUNCH", 6, "Salad")));
        assertEquals("Idli", TodayMealWidgetProvider.mealNames(app, slots.get(0)));
        assertEquals("Rice, Dal, Salad", TodayMealWidgetProvider.mealNames(app, slots.get(1)));
        assertEquals(app.getString(R.string.widget_none),
                TodayMealWidgetProvider.mealNames(app, slots.get(2)));
        assertEquals("Soup", TodayMealWidgetProvider.mealNames(app, slots.get(3)));
    }

    @Test
    public void groupingUsesRowIdsRatherThanUnspecifiedQueryOrder() {
        MealPlanEntity later = meal("Lunch", 2, "Dal");
        later.setId(20);
        MealPlanEntity earlier = meal("LUNCH", 1, "Rice");
        earlier.setId(10);
        List<MealPlanEntity> lunch = TodayMealWidgetProvider.groupMeals(
                Arrays.asList(later, earlier)).get(1);
        assertEquals(Arrays.asList(earlier, later), lunch);
    }

    @Test
    public void tapsUsePlannerForEmptyMultipleAndInvalidIds() {
        android.content.Context app = RuntimeEnvironment.getApplication();
        PendingIntent planner = PendingIntent.getActivity(app, 0,
                new Intent(app, MealPlannerActivity.class), PendingIntent.FLAG_IMMUTABLE);
        assertSame(planner, TodayMealWidgetProvider.createSlotPendingIntent(
                app, 1, 1, Collections.emptyList(), planner));
        assertSame(planner, TodayMealWidgetProvider.createSlotPendingIntent(
                app, 1, 2, Arrays.asList(meal("Lunch", 1, "Rice"), meal("Lunch", 2, "Dal")), planner));
        assertSame(planner, TodayMealWidgetProvider.createSlotPendingIntent(
                app, 1, 3, Collections.singletonList(meal("Snacks", -1, "Unknown")), planner));
    }

    @Test
    public void singleMealIntentIsDistinctPerSlotAndWidgetAndUpdatesRecipeId() {
        android.content.Context app = RuntimeEnvironment.getApplication();
        PendingIntent first = TodayMealWidgetProvider.createSlotPendingIntent(app, 10, 1,
                Collections.singletonList(meal("Breakfast", 19, "Idli")), null);
        PendingIntent second = TodayMealWidgetProvider.createSlotPendingIntent(app, 10, 2,
                Collections.singletonList(meal("Lunch", 21, "Rice")), null);
        PendingIntent anotherWidget = TodayMealWidgetProvider.createSlotPendingIntent(app, 11, 1,
                Collections.singletonList(meal("Breakfast", 42, "Dosa")), null);
        assertNotEquals(first, second);
        assertNotEquals(first, anotherWidget);
        Intent detail = shadowOf(first).getSavedIntent();
        assertEquals(RecipeDetailActivity.class.getName(), detail.getComponent().getClassName());
        assertEquals(19, detail.getIntExtra(RecipeDetailActivity.EXTRA_RECIPE_ID, -1));
        PendingIntent updated = TodayMealWidgetProvider.createSlotPendingIntent(app, 10, 1,
                Collections.singletonList(meal("Breakfast", 23, "Poha")), null);
        assertEquals(first, updated);
        assertEquals(23, shadowOf(updated).getSavedIntent()
                .getIntExtra(RecipeDetailActivity.EXTRA_RECIPE_ID, -1));
    }

    @Test
    public void realWidgetUpdateDisplaysBothLunchRowsFromRoom() {
        TodayMealWidgetProviderTest.WidgetApp app =
                (TodayMealWidgetProviderTest.WidgetApp) RuntimeEnvironment.getApplication();
        LanguageHelper.saveAndApplyLanguage(app, "en");
        String day = new SimpleDateFormat("EEEE", Locale.US).format(new Date());
        String week = MealPlanWeekUtil.getCurrentWeekStartDate();
        // The existing schema permits case variants of a slot; the provider groups them.
        app.disk.execute(() -> {
            MealPlanDao dao = AppDatabase.getInstance(app).mealPlanDao();
            dao.clearAllMealPlans();
            dao.insertOrUpdateMealPlan(new MealPlanEntity(week, day, "Lunch", 1, "Rice"));
            dao.insertOrUpdateMealPlan(new MealPlanEntity(week, day, "lunch", 2, "Dal"));
            dao.insertOrUpdateMealPlan(new MealPlanEntity(week, day, "Breakfast", 3, "Idli"));
            dao.insertOrUpdateMealPlan(new MealPlanEntity("2000-01-03", day, "Lunch", 4, "Old"));
        });
        app.disk.runAll();
        ShadowAppWidgetManager widgets = shadowOf(AppWidgetManager.getInstance(app));
        int id = widgets.createWidget(TodayMealWidgetProvider.class, R.layout.widget_today_meals);
        assertEquals(1, app.disk.runAll());
        TextView lunch = widgets.getViewFor(id).findViewById(R.id.tvWidgetLunch);
        assertEquals(app.getString(R.string.widget_lunch_format, "Rice, Dal"),
                lunch.getText().toString());
        TextView breakfast = widgets.getViewFor(id).findViewById(R.id.tvWidgetBreakfast);
        assertEquals(app.getString(R.string.widget_breakfast_format, "Idli"),
                breakfast.getText().toString());
        TextView dinner = widgets.getViewFor(id).findViewById(R.id.tvWidgetDinner);
        assertEquals(app.getString(R.string.widget_dinner_format, app.getString(R.string.widget_none)),
                dinner.getText().toString());
    }
}
