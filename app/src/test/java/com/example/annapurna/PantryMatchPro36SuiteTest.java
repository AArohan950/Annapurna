// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PantryMatchPro36SuiteTest {

    private static RecipeEntity recipe(int id, String name, String category, int servings,
                                       int prep, int cook, String protein, String ingredients) {
        RecipeEntity r = new RecipeEntity(name, "Chef", category, "");
        r.setId(id);
        r.setServings(servings);
        r.setPrepTimeMinutes(prep);
        r.setCookTimeMinutes(cook);
        r.setProtein(protein);
        r.setIngredients(ingredients);
        return r;
    }

    @Test
    public void quantityShortfallAndMaxServableServingsWork() {
        RecipeEntity paneerButter = recipe(1, "Paneer Masala", "Main Course", 4, 10, 20, "18",
                "250g Paneer\n2 Tomatoes");
        PantryItemEntity paneer = new PantryItemEntity("Paneer", "125g");
        PantryItemEntity tomato = new PantryItemEntity("Tomatoes", "4 pcs");

        List<PantryMatchIntelligenceUtil.RichRecipeMatch> matches =
                PantryMatchIntelligenceUtil.matchAdvanced(
                        Collections.singletonList(paneerButter),
                        Arrays.asList(paneer, tomato),
                        null,
                        new PantryMatchIntelligenceUtil.MatchOptions());

        assertEquals(1, matches.size());
        PantryMatchIntelligenceUtil.RichRecipeMatch m = matches.get(0);
        assertEquals(1, m.shortfallNotes.size());
        assertEquals(2, m.maxServableServings);
    }

    @Test
    public void alternativesOptionalAndGarnishLinesWorkCleanly() {
        RecipeEntity poha = recipe(2, "Kanda Poha", "Breakfast", 2, 5, 10, "6",
                "1 cup Poha\n2 tbsp ghee or oil\n1 Onion\nCoriander for garnish\nLemon wedge (optional)");
        PantryItemEntity p1 = new PantryItemEntity("Flattened rice", "500g");
        PantryItemEntity p2 = new PantryItemEntity("Oil", "1 L");
        PantryItemEntity p3 = new PantryItemEntity("Kanda", "1 kg");

        List<PantryMatchIntelligenceUtil.RichRecipeMatch> matches =
                PantryMatchIntelligenceUtil.matchAdvanced(
                        Collections.singletonList(poha),
                        Arrays.asList(p1, p2, p3),
                        null,
                        new PantryMatchIntelligenceUtil.MatchOptions());

        assertEquals(1, matches.size());
        assertTrue(matches.get(0).isReadyToCook());
        assertEquals(2, matches.get(0).skippedOptional.size());
    }

    @Test
    public void regionalSynonymsTyposCompoundsAndCustomAliasesMatch() {
        Map<String, String> custom = new HashMap<>();
        custom.put("sheera", "suji");

        assertTrue(PantryMatchIntelligenceUtil.ingredientsMatch("Fresh coriander", "Kothimbir", null));
        assertTrue(PantryMatchIntelligenceUtil.ingredientsMatch("200g brinjal", "Baingan", null));
        assertTrue(PantryMatchIntelligenceUtil.ingredientsMatch("1 capsicum", "Shimla mirch", null));
        assertTrue(PantryMatchIntelligenceUtil.ingredientsMatch("200g paneer", "panner", null));
        assertTrue(PantryMatchIntelligenceUtil.ingredientsMatch("1 tbsp ginger garlic paste", "garlic", null));
        assertTrue(PantryMatchIntelligenceUtil.ingredientsMatch("1 cup sheera", "suji", custom));
    }

    @Test
    public void substituteAwareMatchingMarksSwapsInAudit() {
        RecipeEntity dal = recipe(3, "Dal Tadka", "Main Course", 2, 5, 15, "12",
                "1 cup Toor dal\n1 tbsp Ghee");
        PantryItemEntity p1 = new PantryItemEntity("Arhar dal", "500g");
        PantryItemEntity p2 = new PantryItemEntity("Butter", "200g");

        PantryMatchIntelligenceUtil.MatchOptions withoutSwaps = new PantryMatchIntelligenceUtil.MatchOptions();
        withoutSwaps.allowSubstitutes = false;
        assertFalse(PantryMatchIntelligenceUtil.matchAdvanced(
                Collections.singletonList(dal), Arrays.asList(p1, p2), null, withoutSwaps).get(0).isReadyToCook());

        PantryMatchIntelligenceUtil.MatchOptions withSwaps = new PantryMatchIntelligenceUtil.MatchOptions();
        withSwaps.allowSubstitutes = true;
        PantryMatchIntelligenceUtil.RichRecipeMatch hit = PantryMatchIntelligenceUtil.matchAdvanced(
                Collections.singletonList(dal), Arrays.asList(p1, p2), null, withSwaps).get(0);
        assertTrue(hit.isReadyToCook());
        assertEquals(1, hit.matchedViaSwap.size());
    }

    @Test
    public void pinnedRescueModeExclusionsBucketsFiltersAndSortsWork() {
        long now = 1_700_000_000_000L;
        RecipeEntity r1 = recipe(10, "Spinach Paneer", "Main Course", 2, 10, 15, "22",
                "200g Spinach\n200g Paneer");
        RecipeEntity r2 = recipe(11, "Quick Eggs", "Breakfast", 2, 2, 6, "14",
                "2 Eggs\n1 Onion");
        r2.setLastCookedAtMillis(now - 86_400_000L);
        RecipeEntity r3 = recipe(12, "Egg Curry", "Main Course", 2, 10, 20, "18",
                "2 Eggs\n1 Onion\n2 Tomatoes\n1 cup Curd");

        PantryItemEntity palak = new PantryItemEntity("Palak", "250g", now + 2 * 86_400_000L);
        PantryItemEntity paneer = new PantryItemEntity("Paneer", "250g");
        PantryItemEntity eggs = new PantryItemEntity("Eggs", "6 pcs");
        PantryItemEntity onion = new PantryItemEntity("Onion", "1 kg");
        List<PantryItemEntity> pantry = Arrays.asList(palak, paneer, eggs, onion);

        PantryMatchIntelligenceUtil.MatchOptions pinOpts = new PantryMatchIntelligenceUtil.MatchOptions();
        pinOpts.nowMillis = now;
        pinOpts.pinnedMustUse.add("Palak");
        List<PantryMatchIntelligenceUtil.RichRecipeMatch> pinned =
                PantryMatchIntelligenceUtil.matchAdvanced(Arrays.asList(r1, r2, r3), pantry, null, pinOpts);
        assertEquals(1, pinned.size());
        assertEquals("Spinach Paneer", pinned.get(0).recipe.getName());
        assertEquals(1, pinned.get(0).expiringItemsUsed.size());

        PantryMatchIntelligenceUtil.MatchOptions fastOpts = new PantryMatchIntelligenceUtil.MatchOptions();
        fastOpts.nowMillis = now;
        fastOpts.maxTotalMinutes = 15;
        fastOpts.categoryFilter = "Breakfast";
        List<PantryMatchIntelligenceUtil.RichRecipeMatch> breakfast =
                PantryMatchIntelligenceUtil.matchAdvanced(Arrays.asList(r1, r2, r3), pantry, null, fastOpts);
        assertEquals(1, breakfast.size());
        assertTrue(breakfast.get(0).recentlyCooked);

        PantryMatchIntelligenceUtil.MatchOptions bucketOpts = new PantryMatchIntelligenceUtil.MatchOptions();
        bucketOpts.nowMillis = now;
        bucketOpts.bucket = PantryMatchIntelligenceUtil.MissingBucket.MISSING_2;
        assertEquals(1, PantryMatchIntelligenceUtil.matchAdvanced(
                Arrays.asList(r1, r2, r3), pantry, null, bucketOpts).size());

        PantryMatchIntelligenceUtil.MatchOptions protOpts = new PantryMatchIntelligenceUtil.MatchOptions();
        protOpts.nowMillis = now;
        protOpts.sortMode = PantryMatchIntelligenceUtil.SortMode.HIGHEST_PROTEIN;
        List<PantryMatchIntelligenceUtil.RichRecipeMatch> byProt =
                PantryMatchIntelligenceUtil.matchAdvanced(Arrays.asList(r1, r2, r3), pantry, null, protOpts);
        assertEquals("Spinach Paneer", byProt.get(0).recipe.getName());

        PantryMatchIntelligenceUtil.MatchOptions exOpts = new PantryMatchIntelligenceUtil.MatchOptions();
        exOpts.nowMillis = now;
        exOpts.excludedIngredients.add("Eggs");
        exOpts.bucket = PantryMatchIntelligenceUtil.MissingBucket.READY;
        List<PantryMatchIntelligenceUtil.RichRecipeMatch> withoutEggs =
                PantryMatchIntelligenceUtil.matchAdvanced(Arrays.asList(r1, r2, r3), pantry, null, exOpts);
        assertEquals(1, withoutEggs.size());
        assertEquals("Spinach Paneer", withoutEggs.get(0).recipe.getName());
    }

    @Test
    public void comboBuilderUnlockSuggestionsAndFreeformParserWork() {
        List<String> parsed = PantryMatchIntelligenceUtil.parseFreeformIngredientList(
                "1. onion, tomato;\n• paneer\nand spinach");
        assertEquals(4, parsed.size());

        RecipeEntity a = recipe(20, "Palak Soup", "Side Dish", 2, 5, 10, "6", "Spinach\nGarlic");
        RecipeEntity b = recipe(21, "Paneer Bhurji", "Main Course", 2, 5, 10, "18", "Paneer\nOnion");
        List<PantryMatchIntelligenceUtil.ComboSuggestion> combos =
                PantryMatchIntelligenceUtil.findComboPairs(
                        Arrays.asList(a, b), Arrays.asList("Spinach", "Paneer"), null);
        assertEquals(1, combos.size());
        assertEquals("Palak Soup", combos.get(0).first.getName());

        RecipeEntity c = recipe(22, "Dish C", "Main Course", 2, 5, 10, "10", "Rice\nTomato");
        RecipeEntity d = recipe(23, "Dish D", "Main Course", 2, 5, 10, "10", "Rice\nOnion");
        List<PantryMatchIntelligenceUtil.RichRecipeMatch> partials =
                PantryMatchIntelligenceUtil.matchAdvanced(
                        Arrays.asList(c, d),
                        Arrays.asList(new PantryItemEntity("Tomato", "2 pcs"),
                                new PantryItemEntity("Onion", "2 pcs")),
                        null,
                        new PantryMatchIntelligenceUtil.MatchOptions());
        List<PantryMatchIntelligenceUtil.UnlockSuggestion> unlocks =
                PantryMatchIntelligenceUtil.suggestTopUnlockIngredients(partials, 3);
        assertFalse(unlocks.isEmpty());
        assertEquals("rice", unlocks.get(0).ingredientName);
        assertEquals(2, unlocks.get(0).unlockedCount);
    }

    @Test
    public void customSynonymsRecentCombosAndExpandedLeftoversPersist() {
        Context ctx = RuntimeEnvironment.getApplication();
        PantryMatchIntelligenceUtil.saveCustomSynonym(ctx, "atta_test", "wheat_test");
        assertEquals("wheat_test", PantryMatchIntelligenceUtil.loadCustomSynonyms(ctx).get("atta_test"));

        for (int i = 1; i <= 7; i++) {
            PantryMatchIntelligenceUtil.recordRecentCombo(ctx, "combo " + i);
        }
        List<String> recents = PantryMatchIntelligenceUtil.loadRecentCombos(ctx);
        assertEquals(5, recents.size());
        assertEquals("combo 7", recents.get(0));

        assertFalse(ZeroWasteAndSeasonalUtil.suggestLeftoverIdeas("rajma").isEmpty());
        assertFalse(ZeroWasteAndSeasonalUtil.suggestLeftoverIdeas("poha").isEmpty());
        assertFalse(ZeroWasteAndSeasonalUtil.suggestLeftoverIdeas("banana").isEmpty());
        assertFalse(ZeroWasteAndSeasonalUtil.suggestLeftoverIdeas("whey").isEmpty());
        assertFalse(ZeroWasteAndSeasonalUtil.suggestLeftoverIdeas("sabzi").isEmpty());

        RecipeEntity riceRecipe = recipe(30, "Jeera Rice", "Main Course", 2, 5, 15, "4",
                "1 cup Cooked rice\n1 tsp Cumin");
        List<PantryMatchIntelligenceUtil.RichRecipeMatch> vaultHits =
                ZeroWasteAndSeasonalUtil.findVaultLeftoverRecipes(
                        Collections.singletonList(riceRecipe),
                        Collections.singletonList(new PantryItemEntity("Cumin", "50g")),
                        "rice");
        assertEquals(1, vaultHits.size());
        assertNotNull(vaultHits.get(0).recipe);
    }
}
