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

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CoolFeaturesEnginesTest {

    @Test
    public void indianKitchenCompanionHandlesSubsVratLeftoversMildSoakTiffinTimelineAndWhistles() {
        assertFalse(IndianKitchenCompanionUtil.findSubstitutes("1 cup buttermilk").isEmpty());
        assertTrue(IndianKitchenCompanionUtil.findSubstitutes("mystery spice").isEmpty());

        List<String> vrat = IndianKitchenCompanionUtil.findVratSubstitutions("salt, wheat flour, onion, garlic");
        assertTrue(vrat.size() >= 4);

        List<String> remixes = IndianKitchenCompanionUtil.findLeftoverRemixes("cooked rice");
        assertTrue(remixes.contains("Lemon Rice"));

        String mild = IndianKitchenCompanionUtil.buildMildVariantNote("2 green chili, 1 tsp red chili, garam masala");
        assertTrue(mild.contains("Kashmiri"));
        assertTrue(mild.contains("garam masala"));

        assertEquals(10, IndianKitchenCompanionUtil.detectSoakOrFermentHours("Ferment dosa batter overnight"));
        assertEquals(8, IndianKitchenCompanionUtil.detectSoakOrFermentHours("Soak rajma"));
        assertEquals(12, IndianKitchenCompanionUtil.detectSoakOrFermentHours("Sprout moong"));
        assertEquals(0, IndianKitchenCompanionUtil.detectSoakOrFermentHours("Quick toast"));

        RecipeEntity main = new RecipeEntity("Dal", "Home", "Main Course", "");
        main.setPrepTimeMinutes(10);
        main.setCookTimeMinutes(30);
        RecipeEntity breakfast = new RecipeEntity("Poha", "Home", "Breakfast", "");
        breakfast.setPrepTimeMinutes(5);
        breakfast.setCookTimeMinutes(10);
        RecipeEntity side = new RecipeEntity("Raita", "Home", "Side Dish", "");
        side.setPrepTimeMinutes(5);
        side.setCookTimeMinutes(5);

        List<RecipeEntity> combo = IndianKitchenCompanionUtil.buildTiffinCombo(Arrays.asList(main, breakfast, side));
        assertEquals(3, combo.size());

        List<String> timeline = IndianKitchenCompanionUtil.buildParallelTimeline(Arrays.asList(main, breakfast));
        assertEquals(3, timeline.size());
        assertTrue(timeline.get(0).contains("Dal"));
        assertTrue(timeline.get(2).contains("Serve everything hot together"));

        IndianKitchenCompanionUtil.WhistleCounter counter = new IndianKitchenCompanionUtil.WhistleCounter(3);
        assertEquals(0, counter.getCurrent());
        assertFalse(counter.isDone());
        counter.increment();
        counter.increment();
        assertFalse(counter.isDone());
        counter.increment();
        assertTrue(counter.isDone());
        assertTrue(counter.progressLabel().contains("Turn off flame"));
        counter.reset();
        assertEquals(0, counter.getCurrent());
        assertEquals(6, IndianKitchenCompanionUtil.TADKA_ORDER_STEPS.size());
    }

    @Test
    public void budgetPlanningAndHouseholdHandlesConversionsCostsZeroWasteBatchPollGuestsRestockAndShelf() {
        assertEquals(150.0, BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "katori", "ml"), 0.01);
        assertEquals(120.0, BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "cup_atta", "g"), 0.01);
        assertEquals(185.0, BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "cup_rice", "g"), 0.01);
        assertEquals(356.0, BudgetPlanningAndHouseholdUtil.convertKitchenUnit(180, "c", "f"), 0.5);
        assertEquals(176.67, BudgetPlanningAndHouseholdUtil.convertKitchenUnit(350, "f", "c"), 0.5);
        assertEquals(28.35, BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "oz", "g"), 0.05);

        Map<String, Double> prices = new HashMap<>();
        prices.put("paneer", 90.0);
        prices.put("tomato", 15.0);
        assertEquals(105.0, BudgetPlanningAndHouseholdUtil.estimateDishCost("200g Paneer\n2 Tomato", prices), 0.01);

        RecipeEntity r1 = new RecipeEntity("Palak Paneer", "Home", "Main Course", "");
        r1.setId(1);
        r1.setIngredients("spinach\npaneer\nonion\ntomato");
        RecipeEntity r2 = new RecipeEntity("Plain Toast", "Home", "Breakfast", "");
        r2.setId(2);
        r2.setIngredients("bread\nbutter\nonion\ntomato");

        PantryItemEntity expiring = new PantryItemEntity("Spinach", "1 bunch");
        List<RecipeEntity> ranked = BudgetPlanningAndHouseholdUtil.rankZeroWasteRecipes(
                Arrays.asList(r2, r1), Collections.singletonList(expiring));
        assertEquals("Palak Paneer", ranked.get(0).getName());

        String prep = BudgetPlanningAndHouseholdUtil.buildBatchPrepSummary(Arrays.asList(r1, r2));
        assertTrue(prep.contains("onion"));
        assertTrue(prep.contains("tomato"));

        String poll = BudgetPlanningAndHouseholdUtil.formatMealVotePoll(Arrays.asList(r1, r2));
        assertTrue(poll.contains("1. Palak Paneer"));
        assertTrue(poll.contains("2. Plain Toast"));

        assertEquals(4, BudgetPlanningAndHouseholdUtil.effectiveGuestServings(2, 2));
        assertEquals(4, BudgetPlanningAndHouseholdUtil.BUILTIN_ROTATION_TEMPLATES.size());

        long day = 86_400_000L;
        assertEquals(7, BudgetPlanningAndHouseholdUtil.estimateRestockDays(
                Arrays.asList(0L, 7L * day, 14L * day)));

        Context context = RuntimeEnvironment.getApplication();
        BudgetPlanningAndHouseholdUtil.LeftoverEntry entry =
                new BudgetPlanningAndHouseholdUtil.LeftoverEntry("Dal Tadka", 1_000_000L, 3);
        BudgetPlanningAndHouseholdUtil.addLeftoverToShelf(context, entry);
        List<BudgetPlanningAndHouseholdUtil.LeftoverEntry> shelf =
                BudgetPlanningAndHouseholdUtil.listLeftovers(context);
        assertFalse(shelf.isEmpty());
        assertEquals("Dal Tadka", shelf.get(0).dishName);
        assertEquals(1_000_000L + 3L * day, shelf.get(0).expiryMillis());
    }

    @Test
    public void sharingCookbookAndVersioningRoundTripsQrCookbookCompareVersionsAndStories() {
        RecipeEntity recipe = new RecipeEntity("Khichdi", "Home", "Main Course", "");
        recipe.setId(42);
        recipe.setServings(4);
        recipe.setPrepTimeMinutes(10);
        recipe.setCookTimeMinutes(20);
        recipe.setCalories("310");
        recipe.setIngredients("1 cup rice\n1/2 cup moong dal");
        recipe.setInstructions("Wash and pressure cook.");

        String qr = SharingCookbookAndVersioningUtil.encodeCompactQrPayload(recipe);
        RecipeEntity decoded = SharingCookbookAndVersioningUtil.decodeCompactQrPayload(qr);
        assertNotNull(decoded);
        assertEquals("Khichdi", decoded.getName());
        assertEquals(4, decoded.getServings());
        assertNull(SharingCookbookAndVersioningUtil.decodeCompactQrPayload("{}"));

        String html = SharingCookbookAndVersioningUtil.buildCookbookHtml(
                "Grandma Book", "With love", Collections.singletonList(recipe));
        assertTrue(html.contains("Grandma Book"));
        assertTrue(html.contains("Table of Contents"));
        assertTrue(html.contains("Khichdi"));

        RecipeEntity other = new RecipeEntity("Dosa", "Home", "Breakfast", "");
        other.setPrepTimeMinutes(5);
        other.setCookTimeMinutes(10);
        other.setIngredients("1 cup batter");
        String diff = SharingCookbookAndVersioningUtil.compareRecipes(recipe, other);
        assertTrue(diff.contains("Khichdi vs Dosa"));
        assertTrue(diff.contains("30m vs 15m"));

        Context context = RuntimeEnvironment.getApplication();
        SharingCookbookAndVersioningUtil.saveVersionSnapshot(
                context, 42, new SharingCookbookAndVersioningUtil.VersionSnapshot(
                        123456L, "Khichdi", "rice", "cook", "less salt"));
        List<SharingCookbookAndVersioningUtil.VersionSnapshot> versions =
                SharingCookbookAndVersioningUtil.listVersionSnapshots(context, 42);
        assertEquals(1, versions.size());
        assertEquals("less salt", versions.get(0).note);

        SharingCookbookAndVersioningUtil.saveFamilyStory(context, 42, "Sunday comfort dish");
        assertEquals("Sunday comfort dish", SharingCookbookAndVersioningUtil.getFamilyStory(context, 42));
    }

    @Test
    public void discoveryDelightAndSeasonsCoversRandomCuisinesMilestonesProduceMoodsAndReadout() {
        RecipeEntity poha = new RecipeEntity("Indori Poha", "Home", "Breakfast", "");
        poha.setPrepTimeMinutes(5);
        poha.setCookTimeMinutes(10);
        RecipeEntity dhokla = new RecipeEntity("Khaman Dhokla", "Home", "Snacks", "");
        RecipeEntity idli = new RecipeEntity("Soft Idli", "Home", "Breakfast", "");
        RecipeEntity lassi = new RecipeEntity("Sweet Lassi", "Home", "Beverage", "");
        RecipeEntity pakora = new RecipeEntity("Onion Pakora", "Home", "Snacks", "");

        List<RecipeEntity> vault = Arrays.asList(poha, dhokla, idli, lassi, pakora);
        assertNotNull(DiscoveryDelightAndSeasonsUtil.pickRandomFiltered(vault, "", 7L));
        assertNull(DiscoveryDelightAndSeasonsUtil.pickRandomFiltered(Collections.emptyList(), "", 7L));

        Set<String> cuisines = DiscoveryDelightAndSeasonsUtil.discoverCuisines(vault);
        assertTrue(cuisines.contains("Maharashtra"));
        assertTrue(cuisines.contains("Gujarat"));
        assertTrue(cuisines.contains("Tamil Nadu"));
        assertTrue(cuisines.contains("Punjab"));

        List<String> badges = DiscoveryDelightAndSeasonsUtil.computeMilestones(26, 12, 6);
        assertTrue(badges.contains("Family Archivist (25+ saved)"));
        assertTrue(badges.contains("Atlas Master (6+ cuisines)"));

        assertTrue(DiscoveryDelightAndSeasonsUtil.getSeasonalProduce(1).contains("Palak (Spinach)"));
        assertTrue(DiscoveryDelightAndSeasonsUtil.getSeasonalProduce(4).contains("Mango"));
        assertTrue(DiscoveryDelightAndSeasonsUtil.getSeasonalProduce(7).contains("Bhindi (Okra)"));
        assertTrue(DiscoveryDelightAndSeasonsUtil.getSeasonalProduce(10).contains("Pumpkin"));
        assertTrue(DiscoveryDelightAndSeasonsUtil.getSeasonalProduce(13).isEmpty());

        assertTrue(DiscoveryDelightAndSeasonsUtil.matchesMood(pakora, DiscoveryDelightAndSeasonsUtil.MOOD_COZY_RAINY));
        assertTrue(DiscoveryDelightAndSeasonsUtil.matchesMood(lassi, DiscoveryDelightAndSeasonsUtil.MOOD_BEAT_HEAT));
        assertTrue(DiscoveryDelightAndSeasonsUtil.matchesMood(poha, DiscoveryDelightAndSeasonsUtil.MOOD_LATE_NIGHT));

        GroceryItemEntity tomato = new GroceryItemEntity("Tomato", "Manual");
        GroceryItemEntity salt = new GroceryItemEntity("Salt", "Manual");
        salt.setPurchased(true);
        String readout = DiscoveryDelightAndSeasonsUtil.formatAisleReadoutText(Arrays.asList(tomato, salt));
        assertTrue(readout.contains("Tomato"));
        assertFalse(readout.contains("Salt"));
        assertEquals("Your grocery list is complete.",
                DiscoveryDelightAndSeasonsUtil.formatAisleReadoutText(Collections.singletonList(salt)));
    }

    @Test
    public void kitchenToolsDialogHelperOpensMenuWithoutCrashing() {
        try (org.robolectric.android.controller.ActivityController<Activity> controller =
                     Robolectric.buildActivity(Activity.class).create()) {
            Activity activity = controller.get();
            activity.setTheme(R.style.Theme_Annapurna);
            RecipeEntity recipe = new RecipeEntity("Dal Fry", "Home", "Main Course", "");
            recipe.setId(99);
            recipe.setIngredients("1 cup dal\n1 tbsp ghee\n2 green chili");
            KitchenToolsDialogHelper.showMenu(activity, recipe, 2);
            assertNotNull(ShadowDialog.getLatestDialog());
            assertTrue(ShadowDialog.getLatestDialog().isShowing());
        }
    }
}
