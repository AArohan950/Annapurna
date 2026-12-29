// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class UiPolishAndLiveScreensTest {

    @Test
    public void recipeDescriptionExtractorHandlesPromoStopMetadataAndInlineSplit() {
        assertTrue(RecipeDescriptionExtractor.isStopSectionHeader("music"));
        assertTrue(RecipeDescriptionExtractor.isSocialPromoLine("Follow us on Instagram"));
        assertTrue(RecipeDescriptionExtractor.isMetadataOnlyLine("Serves 4", 2, true));
        assertFalse(RecipeDescriptionExtractor.isMetadataOnlyLine("Chop onions", 2, false));
        assertTrue(RecipeDescriptionExtractor.isAllCapsTitle("MASALA CHAI", 2));
        assertTrue(RecipeDescriptionExtractor.isBulletLine("* 1 cup rice"));

        String split = RecipeDescriptionExtractor.splitInlineSectionHeaders(
                "Intro Ingredients: 1 cup rice Method: boil",
                s -> s.equals("ingredients") || s.equals("method") ? 1 : -1);
        assertTrue(split.contains("\nIngredients:"));
        assertTrue(split.contains("\nMethod:"));
    }

    @Test
    public void groceryToolsAndMealPlannerToolsDialogsOpenSafely() {
        try (ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class).create()) {
            Activity activity = controller.get();
            activity.setTheme(R.style.Theme_Annapurna);

            GroceryItemEntity tomato = new GroceryItemEntity("Tomato", "Manual");
            GroceryToolsDialogHelper.showMenu(activity, Collections.singletonList(tomato));
            assertNotNull(ShadowDialog.getLatestDialog());
            assertTrue(ShadowDialog.getLatestDialog().isShowing());

            MealPlanEntity plan = new MealPlanEntity("Monday", "Dinner", 1, "Dal Fry");
            RecipeEntity recipe = new RecipeEntity("Dal Fry", "Home", "Main Course", "");
            recipe.setId(1);
            MealPlannerToolsDialogHelper.showMenu(
                    activity,
                    Collections.singletonList(plan),
                    Collections.singletonList(recipe),
                    shifted -> assertEquals("Tuesday", shifted.get(0).getDayOfWeek()));
            assertNotNull(ShadowDialog.getLatestDialog());
            assertTrue(ShadowDialog.getLatestDialog().isShowing());
        }
    }

    @Test
    public void groupedKitchenToolsMenuOpensCleanly() {
        try (ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class).create()) {
            Activity activity = controller.get();
            activity.setTheme(R.style.Theme_Annapurna);
            RecipeEntity recipe = new RecipeEntity("Dal", "Home", "Main Course", "");
            recipe.setId(10);
            KitchenToolsDialogHelper.showMenu(activity, recipe, 2, 1);
            assertNotNull(ShadowDialog.getLatestDialog());
            assertTrue(ShadowDialog.getLatestDialog().isShowing());
        }
    }
}
