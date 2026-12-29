// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class NewFlowsAndUiTest {

    @Test
    public void htmlEntityDecoderHandlesNamedNumericHexAndMalformedEntities() {
        assertEquals("Paneer & Dal's ½ cup",
                HtmlEntityDecoder.decodeEntities("Paneer &amp; Dal&#39;s &#xbd; cup"));
        assertEquals("bad &; &#0; &unknown;",
                HtmlEntityDecoder.decodeEntities("bad &; &#0; &unknown;"));
        assertNull(HtmlEntityDecoder.scanEntity("&notclosed", 0));
    }

    @Test
    public void macroRadarChartViewUpdatesVisibilityAndAccessibilityDescription() {
        Context context = RuntimeEnvironment.getApplication();
        context.setTheme(R.style.Theme_Annapurna);
        MacroRadarChartView view = new MacroRadarChartView(context);
        view.setRatios(new float[]{0.5f, 0.4f, 0.3f, 0.25f, 0.1f});
        assertEquals(View.VISIBLE, view.getVisibility());
        CharSequence desc = view.getContentDescription();
        assertNotNull(desc);
        assertTrue(desc.toString().contains("50%"));
        assertTrue(desc.toString().contains("10%"));

        view.measure(
                View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        assertEquals(360, view.getMeasuredWidth());
        assertTrue(view.getMeasuredHeight() > 0);

        view.setRatios(null);
        assertEquals(View.GONE, view.getVisibility());
    }

    @Test
    public void nutritionAndPantryFiltersAndMostCookedSortWorkCorrectly() {
        RecipeEntity r1 = new RecipeEntity("Paneer Bhurji", "Chef", "Breakfast", "");
        r1.setId(1);
        r1.setProtein("24");
        r1.setCalories("320");
        r1.setCookCount(5);
        r1.setLastCookedAtMillis(500L);

        RecipeEntity r2 = new RecipeEntity("Rich Halwa", "Chef", "Sweets", "");
        r2.setId(2);
        r2.setProtein("4");
        r2.setCalories("580");
        r2.setCookCount(1);
        r2.setLastCookedAtMillis(100L);

        RecipeEntity r3 = new RecipeEntity("Dal Fry", "Chef", "Main Course", "");
        r3.setId(3);
        r3.setProtein("12");
        r3.setCalories("280");
        r3.setCookCount(5);
        r3.setLastCookedAtMillis(900L);

        assertTrue(RecipeFilterHelper.matchesCategory(r1, RecipeFilterHelper.CATEGORY_HIGH_PROTEIN));
        assertFalse(RecipeFilterHelper.matchesCategory(r2, RecipeFilterHelper.CATEGORY_HIGH_PROTEIN));
        assertTrue(RecipeFilterHelper.matchesCategory(r1, RecipeFilterHelper.CATEGORY_UNDER_400));
        assertTrue(RecipeFilterHelper.matchesCategory(r3, RecipeFilterHelper.CATEGORY_UNDER_400));
        assertFalse(RecipeFilterHelper.matchesCategory(r2, RecipeFilterHelper.CATEGORY_UNDER_400));

        Set<Integer> readyIds = new HashSet<>(Collections.singletonList(3));
        assertTrue(RecipeFilterHelper.matchesCategoryWithPantry(r3, RecipeFilterHelper.CATEGORY_READY_PANTRY, readyIds));
        assertFalse(RecipeFilterHelper.matchesCategoryWithPantry(r1, RecipeFilterHelper.CATEGORY_READY_PANTRY, readyIds));

        List<RecipeEntity> sorted = RecipeFilterHelper.filterRecipes(
                Arrays.asList(r1, r2, r3), "", RecipeFilterHelper.CATEGORY_ALL,
                0, Collections.emptyList(), Collections.emptyList(),
                RecipeFilterHelper.SORT_MOST_COOKED, Locale.ROOT);
        assertEquals(3, sorted.get(0).getId()); // Same cookCount=5, more recent timestamp
        assertEquals(1, sorted.get(1).getId());
        assertEquals(2, sorted.get(2).getId());
    }

    @Test
    public void backupRoundTripPreservesCookLogFields() throws Exception {
        RecipeEntity recipe = new RecipeEntity("Chana Masala", "Mom", "Main Course", "");
        recipe.setCookCount(7);
        recipe.setLastCookedAtMillis(1700000000000L);
        String json = BackupHelper.serializeRecipesToJsonString(Collections.singletonList(recipe));
        List<RecipeEntity> parsed = BackupHelper.parseRecipesFromJsonString(json);
        assertEquals(1, parsed.size());
        assertEquals(7, parsed.get(0).getCookCount());
        assertEquals(1700000000000L, parsed.get(0).getLastCookedAtMillis());
    }

    @Test
    public void dialogHelpersShowMultiUrlPickerAndToolsMenuCleanly() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        activity.setTheme(R.style.Theme_Annapurna);
        AddRecipeDialogHelper.showMultiUrlPicker(
                activity,
                Arrays.asList("https://example.com/a", "https://example.com/b"),
                url -> {});
        assertNotNull(ShadowAlertDialog.getLatestDialog());
        assertTrue(ShadowAlertDialog.getLatestDialog().isShowing());
        ShadowAlertDialog.getLatestDialog().dismiss();

        ImportToolsDialogHelper.showToolsMenu(activity, new ImportToolsDialogHelper.ImportCallbacks() {
            @Override public String getIngredientsText() { return ""; }
            @Override public String getInstructionsText() { return ""; }
            @Override public int getServings() { return 2; }
            @Override public String getCurrentUrl() { return ""; }
            @Override public void onApplyEstimatedMacros(String k, String p, String c, String f, String fib, String na, String src) {}
            @Override public void onImportUrlRequested(String url) {}
            @Override public void onTranslateAgainRequested() {}
            @Override public void onAssistedHtmlExtracted(String html, String url) {}
        });
        assertNotNull(ShadowAlertDialog.getLatestDialog());
        assertTrue(ShadowAlertDialog.getLatestDialog().isShowing());
    }
}
