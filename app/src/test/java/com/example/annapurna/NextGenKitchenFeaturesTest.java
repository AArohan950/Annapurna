// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ColorMatrix;
import android.view.KeyEvent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class NextGenKitchenFeaturesTest {

    @Test
    public void sensorsAndMotionHelpersWorkSafely() {
        assertEquals(KitchenSensorsAndMotionUtil.VolumeStepAction.NEXT_STEP,
                KitchenSensorsAndMotionUtil.resolveVolumeStepAction(KeyEvent.KEYCODE_VOLUME_UP, true));
        assertEquals(KitchenSensorsAndMotionUtil.VolumeStepAction.PREV_STEP,
                KitchenSensorsAndMotionUtil.resolveVolumeStepAction(KeyEvent.KEYCODE_VOLUME_DOWN, true));
        assertEquals(KitchenSensorsAndMotionUtil.VolumeStepAction.NONE,
                KitchenSensorsAndMotionUtil.resolveVolumeStepAction(KeyEvent.KEYCODE_VOLUME_UP, false));

        assertTrue(KitchenSensorsAndMotionUtil.shouldDimScreen(60_000L, 45_000L));
        assertFalse(KitchenSensorsAndMotionUtil.shouldDimScreen(10_000L, 45_000L));
        assertEquals(0.05f, KitchenSensorsAndMotionUtil.clampDimBrightness(0.01f), 0.001f);
        assertEquals(1.0f, KitchenSensorsAndMotionUtil.clampDimBrightness(2.5f), 0.001f);

        assertEquals("Timer: 04:12", KitchenSensorsAndMotionUtil.formatTileStateLabel("04:12", "Dal"));
        assertEquals("Today: Dal", KitchenSensorsAndMotionUtil.formatTileStateLabel("", "Dal"));
        assertEquals("Open Annapurna", KitchenSensorsAndMotionUtil.formatTileStateLabel("", ""));

        String notif = KitchenSensorsAndMotionUtil.buildCookingNotificationSummary(
                "Khichdi", 1, 4, "Simmer gently.", 125L);
        assertTrue(notif.contains("Khichdi (Step 2/4)"));
        assertTrue(notif.contains("2:05 left"));
        assertTrue(notif.contains("Simmer gently."));

        assertTrue(KitchenSensorsAndMotionUtil.isTabletopSplitPreferred(true, true));
        assertFalse(KitchenSensorsAndMotionUtil.isTabletopSplitPreferred(true, false));

        KitchenSensorsAndMotionUtil.ProximityWaveDetector wave =
                new KitchenSensorsAndMotionUtil.ProximityWaveDetector(3.0f, 800L);
        assertFalse(wave.onDistanceReading(1.0f, 1000L));
        assertTrue(wave.onDistanceReading(5.0f, 1200L));
        assertFalse(wave.onDistanceReading(1.0f, 1400L));
        assertFalse(wave.onDistanceReading(5.0f, 1500L));
        assertFalse(wave.onDistanceReading(1.0f, 2100L));
        assertTrue(wave.onDistanceReading(5.0f, 2200L));

        KitchenSensorsAndMotionUtil.ShakeDetector shake =
                new KitchenSensorsAndMotionUtil.ShakeDetector(2.5f, 1000L);
        assertFalse(shake.onAcceleration(0f, 9.8f, 0f, 1000L));
        assertTrue(shake.onAcceleration(30f, 0f, 0f, 1200L));
        assertFalse(shake.onAcceleration(30f, 0f, 0f, 1500L));
        assertTrue(shake.onAcceleration(30f, 0f, 0f, 2500L));
    }

    @Test
    public void householdPlannerAndAutomationHelpersWorkEndToEnd() {
        MealPlanEntity mon = new MealPlanEntity("Monday", "Dinner", 1, "Dal Fry");
        String ics = HouseholdPlannerAndAutomationUtil.buildMealPlanIcs(
                Collections.singletonList(mon), "Family Meals", 2026, 12, 28);
        assertTrue(ics.contains("BEGIN:VCALENDAR"));
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261228"));
        assertTrue(ics.contains("SUMMARY:Dinner: Dal Fry"));

        Context context = RuntimeEnvironment.getApplication();
        HouseholdPlannerAndAutomationUtil.RecurringMealRule rule =
                new HouseholdPlannerAndAutomationUtil.RecurringMealRule("Sunday", "Breakfast", 7, "Poha");
        HouseholdPlannerAndAutomationUtil.saveRecurringRules(context, Collections.singletonList(rule));
        assertEquals(1, HouseholdPlannerAndAutomationUtil.loadRecurringRules(context).size());

        List<MealPlanEntity> applied = HouseholdPlannerAndAutomationUtil.applyRecurringRules(
                Collections.singletonList(mon), Collections.singletonList(rule));
        assertEquals(2, applied.size());

        List<HouseholdPlannerAndAutomationUtil.TiffinPackingItem> defaults =
                HouseholdPlannerAndAutomationUtil.loadTiffinChecklist(context);
        assertFalse(defaults.isEmpty());
        defaults.get(0).packed = true;
        HouseholdPlannerAndAutomationUtil.saveTiffinChecklist(context, defaults);
        assertTrue(HouseholdPlannerAndAutomationUtil.loadTiffinChecklist(context).get(0).packed);

        RecipeEntity safeJain = new RecipeEntity("Lauki Sabzi", "Home", "Main Course", "");
        safeJain.setIngredients("bottle gourd, cumin, ghee");
        RecipeEntity hasOnion = new RecipeEntity("Pyaz Pakora", "Home", "Snacks", "");
        hasOnion.setIngredients("onion, besan, oil");
        List<RecipeEntity> safe = HouseholdPlannerAndAutomationUtil.filterSafeRecipesForGuests(
                Arrays.asList(safeJain, hasOnion), Collections.singletonList(WellnessNutritionAndGroceryUtil.TAG_JAIN));
        assertEquals(1, safe.size());
        assertEquals("Lauki Sabzi", safe.get(0).getName());

        String invite = HouseholdPlannerAndAutomationUtil.buildPotluckInviteText(
                "New Year Dinner", "Shashank", 6, Collections.singletonList("Dal: Priya"), "Bring bowls");
        assertTrue(invite.contains("New Year Dinner"));
        assertTrue(invite.contains("Guests: 6"));
        assertTrue(invite.contains("Bring bowls"));

        List<MealPlanEntity> shifted = HouseholdPlannerAndAutomationUtil.shiftMealPlanDays(
                Collections.singletonList(mon), 2);
        assertEquals("Wednesday", shifted.get(0).getDayOfWeek());

        RecipeEntity frequent = new RecipeEntity("Daily Dal", "Home", "Main Course", "");
        frequent.setIngredients("toor dal, turmeric, salt");
        frequent.setCookCount(4);
        frequent.setLastCookedAtMillis(10_000_000L);
        PantryItemEntity dal = new PantryItemEntity("Toor Dal", "1 kg");
        List<String> low = HouseholdPlannerAndAutomationUtil.predictLowStockStaples(
                Collections.singletonList(frequent), Collections.singletonList(dal), 10_500_000L, 14);
        assertEquals(Collections.singletonList("Toor Dal"), low);
    }

    @Test
    public void recipeCraftMediaAndDiffHelpersWorkCorrectly() {
        ColorMatrix matrix = RecipeCraftMediaAndDiffUtil.createScanContrastColorMatrix();
        assertNotNull(matrix);
        assertTrue(RecipeCraftMediaAndDiffUtil.buildVoiceMemoFileName(12, 999L).endsWith(".m4a"));
        assertTrue(RecipeCraftMediaAndDiffUtil.QUICK_UNIT_CHIPS.contains("katori"));

        Context context = RuntimeEnvironment.getApplication();
        RecipeCraftMediaAndDiffUtil.addResultPhoto(context, 5,
                new RecipeCraftMediaAndDiffUtil.ResultPhotoEntry("content://photo/1", 100L, "Crispy!"));
        assertEquals(1, RecipeCraftMediaAndDiffUtil.listResultPhotos(context, 5).size());

        RecipeCraftMediaAndDiffUtil.addVoiceMemo(context, 5,
                new RecipeCraftMediaAndDiffUtil.VoiceMemoEntry("/local/tip.m4a", 5000L, 200L, "Mom tip"));
        assertEquals(1, RecipeCraftMediaAndDiffUtil.listVoiceMemos(context, 5).size());

        RecipeEntity r1 = new RecipeEntity("Paneer Butter Masala", "Home", "Main Course", "");
        r1.setId(1);
        r1.setIngredients("paneer\ntomato\nbutter\ncream\ncashew");
        RecipeEntity r2 = new RecipeEntity("Paneer Butter Masala Copy", "Home", "Main Course", "");
        r2.setId(2);
        r2.setIngredients("paneer\ntomato\nbutter\ncream\ncashew");
        List<RecipeCraftMediaAndDiffUtil.DuplicateCandidate> dupes =
                RecipeCraftMediaAndDiffUtil.findNearDuplicates(r1, Collections.singletonList(r2), 0.5);
        assertEquals(1, dupes.size());
        assertTrue(dupes.get(0).similarity > 0.7);

        RecipeEntity dosa = new RecipeEntity("Idli Dosa Batter", "Home", "Breakfast", "");
        dosa.setPrepTimeMinutes(20);
        dosa.setCookTimeMinutes(15);
        dosa.setInstructions("Grind and ferment overnight.");
        RecipeCraftMediaAndDiffUtil.TimeBreakdown tb = RecipeCraftMediaAndDiffUtil.computeTimeBreakdown(dosa);
        assertEquals(20, tb.prepMinutes);
        assertEquals(15, tb.activeCookMinutes);
        assertEquals(600, tb.passiveRestMinutes);
        assertEquals(635, tb.totalMinutes());

        RecipeCraftMediaAndDiffUtil.saveStepNote(context, 5, 2, "Induction level 4");
        assertEquals("Induction level 4", RecipeCraftMediaAndDiffUtil.getStepNote(context, 5, 2));

        List<RecipeCraftMediaAndDiffUtil.DiffLine> diff =
                RecipeCraftMediaAndDiffUtil.computeLineDiff("salt\nonion", "salt\ngarlic");
        assertTrue(diff.size() == 3);
    }

    @Test
    public void wellnessNutritionAndSmartGroceryHelpersWorkAccurately() {
        String adherence = WellnessNutritionAndGroceryUtil.evaluateWeeklyAdherence(
                new WellnessNutritionAndGroceryUtil.MacroTargets(2000, 100, 200, 60, 25),
                new WellnessNutritionAndGroceryUtil.MacroTargets(2000, 100, 250, 60, 25));
        assertTrue(adherence.contains("Cal: 100%"));
        assertTrue(adherence.contains("Carbs: 80%"));

        RecipeEntity carbHeavy = new RecipeEntity("Plain Rice", "Home", "Main Course", "");
        carbHeavy.setCarbs("55");
        carbHeavy.setProtein("5");
        carbHeavy.setIngredients("1 cup rice\n2 tbsp oil\n1 tsp salt");
        assertTrue(WellnessNutritionAndGroceryUtil.suggestPlateBalance(carbHeavy).contains("Carb heavy"));

        WellnessNutritionAndGroceryUtil.UsageEstimate usage =
                WellnessNutritionAndGroceryUtil.estimateOilGheeSaltTeaspoons(Collections.singletonList(carbHeavy));
        assertEquals(3.0, usage.oilTeaspoons, 0.01);
        assertEquals(1.0, usage.saltTeaspoons, 0.01);

        assertFalse(WellnessNutritionAndGroceryUtil.auditDietaryTag(
                carbHeavy, WellnessNutritionAndGroceryUtil.TAG_KETO).passed);
        assertTrue(WellnessNutritionAndGroceryUtil.auditDietaryTag(
                carbHeavy, WellnessNutritionAndGroceryUtil.TAG_VEGAN).passed);

        Context context = RuntimeEnvironment.getApplication();
        WellnessNutritionAndGroceryUtil.resetWaterGlasses(context);
        assertEquals(1, WellnessNutritionAndGroceryUtil.incrementWaterGlasses(context));
        assertEquals(2, WellnessNutritionAndGroceryUtil.incrementWaterGlasses(context));
        assertFalse(WellnessNutritionAndGroceryUtil.getFastingReminderSchedule().isEmpty());

        carbHeavy.setCalories("400");
        WellnessNutritionAndGroceryUtil.PortionMacros pm =
                WellnessNutritionAndGroceryUtil.scaleMacrosForPortion(carbHeavy, 1.5);
        assertEquals(600.0, pm.calories, 0.01);

        GroceryItemEntity tomato = new GroceryItemEntity("Tomato", "Manual");
        GroceryItemEntity milk = new GroceryItemEntity("Milk", "Manual");
        GroceryItemEntity rice = new GroceryItemEntity("Rice", "Manual");
        GroceryItemEntity bread = new GroceryItemEntity("Bread", "Manual");
        String widget = WellnessNutritionAndGroceryUtil.formatWidgetChecklistSummary(
                Arrays.asList(tomato, milk), 1);
        assertEquals("[ ] Tomato", widget);

        Map<String, List<GroceryItemEntity>> shops = WellnessNutritionAndGroceryUtil.splitGroceryByShop(
                Arrays.asList(tomato, milk, rice, bread));
        assertEquals(1, shops.get("Sabzi Mandi").size());
        assertEquals(1, shops.get("Dairy").size());
        assertEquals(1, shops.get("Kirana").size());
        assertEquals(1, shops.get("Bakery").size());

        WellnessNutritionAndGroceryUtil.saveBarcodeEntry(context, "8901234567890", "Amul Paneer 200g");
        assertEquals("Amul Paneer 200g",
                WellnessNutritionAndGroceryUtil.lookupBarcodeEntry(context, "8901234567890"));

        WellnessNutritionAndGroceryUtil.recordStaplePrice(context, "Tomato", 40.0);
        WellnessNutritionAndGroceryUtil.recordStaplePrice(context, "Tomato", 42.0);
        WellnessNutritionAndGroceryUtil.recordStaplePrice(context, "Tomato", 65.0);
        assertTrue(WellnessNutritionAndGroceryUtil.isPriceSpike(
                WellnessNutritionAndGroceryUtil.getPriceHistory(context, "Tomato")));

        assertEquals(3, WellnessNutritionAndGroceryUtil.buildDynamicShortcutSpecs().size());
        WellnessNutritionAndGroceryUtil.BulkComparison bulk =
                WellnessNutritionAndGroceryUtil.compareBulkPrices("500g", 500, 85, "1kg", 1000, 155);
        assertEquals("1kg", bulk.winnerLabel);
        assertTrue(bulk.percentSaved > 8.0);
    }

    @Test
    public void sharingPrivacyBackupAndExportHelpersWorkCleanly() {
        assertEquals("http://192.168.1.5:8080/",
                SharingPrivacyBackupAndExportUtil.formatLanAddress("192.168.1.5", 8080));

        RecipeEntity r = new RecipeEntity("Dal Tadka", "Home", "Main Course", "");
        r.setServings(4);
        r.setCalories("280");
        r.setIngredients("1 cup dal\n1 tbsp ghee");
        r.setInstructions("Cook dal.\nAdd tadka.");

        String html = SharingPrivacyBackupAndExportUtil.buildLanIndexHtml("Family Kitchen", Collections.singletonList(r));
        assertTrue(html.contains("Family Kitchen"));
        assertTrue(html.contains("Dal Tadka"));

        Context context = RuntimeEnvironment.getApplication();
        SharingPrivacyBackupAndExportUtil.setAppLockEnabled(context, true);
        assertTrue(SharingPrivacyBackupAndExportUtil.isAppLockEnabled(context));
        SharingPrivacyBackupAndExportUtil.setReadOnlyGuestMode(context, true);
        assertTrue(SharingPrivacyBackupAndExportUtil.isReadOnlyGuestMode(context));

        List<String> prune = SharingPrivacyBackupAndExportUtil.selectBackupsToPrune(
                Arrays.asList("b4.zip", "b3.zip", "b2.zip", "b1.zip"), 2);
        assertEquals(Arrays.asList("b2.zip", "b1.zip"), prune);

        Bitmap card = SharingPrivacyBackupAndExportUtil.renderRecipeCardBitmap(r, 640, 400);
        assertEquals(640, card.getWidth());
        assertEquals(400, card.getHeight());

        String md = SharingPrivacyBackupAndExportUtil.toMarkdownWithFrontmatter(r);
        assertTrue(md.startsWith("---\ntitle: \"Dal Tadka\""));
        assertTrue(md.contains("## Ingredients"));
        assertTrue(md.contains("1. Cook dal."));
    }
}
