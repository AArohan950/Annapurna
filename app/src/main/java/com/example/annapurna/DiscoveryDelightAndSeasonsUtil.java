// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Discovery and delight utilities: spin the wheel picker, cuisine atlas tracker,
 * quiet cooking milestones, seasonal Indian produce calendar, mood/weather
 * filters, and hands free grocery readout formatter.
 */
public final class DiscoveryDelightAndSeasonsUtil {

    public static final String MOOD_COZY_RAINY = "COZY_RAINY";
    public static final String MOOD_BEAT_HEAT = "BEAT_THE_HEAT";
    public static final String MOOD_POST_WORKOUT = "POST_WORKOUT";
    public static final String MOOD_LATE_NIGHT = "LATE_NIGHT_10M";

    private DiscoveryDelightAndSeasonsUtil() {
    }

    /** Picks a filtered random recipe deterministically for spin the wheel animations. */
    public static RecipeEntity pickRandomFiltered(
            List<RecipeEntity> recipes, String categoryFilter, long seed) {
        List<RecipeEntity> pool = new ArrayList<>();
        if (recipes != null) {
            for (RecipeEntity r : recipes) {
                if (r != null && (categoryFilter == null || categoryFilter.isEmpty()
                        || RecipeFilterHelper.matchesCategory(r, categoryFilter))) {
                    pool.add(r);
                }
            }
        }
        if (pool.isEmpty()) return null;
        return pool.get(new Random(seed).nextInt(pool.size()));
    }

    /** Discovers regional Indian and global cuisines represented in a recipe vault. */
    public static Set<String> discoverCuisines(List<RecipeEntity> recipes) {
        Set<String> found = new LinkedHashSet<>();
        if (recipes == null) return found;
        for (RecipeEntity r : recipes) {
            if (r == null) continue;
            String text = (nullToEmpty(r.getName()) + " " + nullToEmpty(r.getCategory())
                    + " " + nullToEmpty(r.getOccasion()) + " " + nullToEmpty(r.getDietaryTags()))
                    .toLowerCase(Locale.ROOT);
            if (containsAny(text, "poha", "misal", "thalipeeth", "modak", "maharashtra")) found.add("Maharashtra");
            if (containsAny(text, "makhani", "lassi", "sarson", "chole", "paratha", "punjab")) found.add("Punjab");
            if (containsAny(text, "dhokla", "thepla", "undhiyu", "khandvi", "gujarat")) found.add("Gujarat");
            if (containsAny(text, "rasam", "sambar", "idli", "dosa", "pongal", "tamil")) found.add("Tamil Nadu");
            if (containsAny(text, "luchi", "kosha", "rasgulla", "bengal", "shorshe")) found.add("Bengal");
            if (containsAny(text, "appam", "avial", "puttu", "kerala", "payasam")) found.add("Kerala");
            if (containsAny(text, "pasta", "risotto", "pizza", "italian")) found.add("Italy");
            if (containsAny(text, "taco", "quesadilla", "burrito", "mexican")) found.add("Mexico");
            if (containsAny(text, "thai", "pad thai", "green curry")) found.add("Thailand");
            if (containsAny(text, "noodles", "fried rice", "manchurian", "chinese")) found.add("China");
        }
        return found;
    }

    /** Computes quiet offline kitchen milestones from vault and cooking log metrics. */
    public static List<String> computeMilestones(
            int totalRecipes, int totalCookedMeals, int cuisinesCount) {
        List<String> badges = new ArrayList<>();
        if (totalRecipes >= 5) badges.add("Recipe Collector (5+ saved)");
        if (totalRecipes >= 25) badges.add("Family Archivist (25+ saved)");
        if (totalCookedMeals >= 1) badges.add("First Home Cooked Meal");
        if (totalCookedMeals >= 10) badges.add("Consistent Home Chef (10+ cooked)");
        if (cuisinesCount >= 3) badges.add("Kitchen Explorer (3+ cuisines)");
        if (cuisinesCount >= 6) badges.add("Atlas Master (6+ cuisines)");
        return badges;
    }

    /** Returns peak affordable seasonal Indian produce for a 1-based month (1=Jan..12=Dec). */
    public static List<String> getSeasonalProduce(int month1To12) {
        switch (month1To12) {
            case 12:
            case 1:
            case 2:
                return Arrays.asList("Palak (Spinach)", "Gajar (Carrots)", "Green Peas", "Methi", "Cauliflower");
            case 3:
            case 4:
            case 5:
                return Arrays.asList("Mango", "Cucumber", "Watermelon", "Bottle Gourd", "Raw Mango");
            case 6:
            case 7:
            case 8:
                return Arrays.asList("Bhindi (Okra)", "Sweet Corn", "Jamun", "Cluster Beans", "Ginger");
            case 9:
            case 10:
            case 11:
                return Arrays.asList("Pumpkin", "Sweet Potato", "Amla", "Beetroot", "Radish");
            default:
                return Collections.emptyList();
        }
    }

    public static boolean matchesMood(RecipeEntity recipe, String mood) {
        if (recipe == null || mood == null) return false;
        String text = (nullToEmpty(recipe.getName()) + " " + nullToEmpty(recipe.getCategory())).toLowerCase(Locale.ROOT);
        int totalTime = recipe.getPrepTimeMinutes() + recipe.getCookTimeMinutes();
        switch (mood) {
            case MOOD_COZY_RAINY:
                return containsAny(text, "pakora", "bhaji", "chai", "soup", "khichdi", "samosa", "maggi");
            case MOOD_BEAT_HEAT:
                return containsAny(text, "lassi", "raita", "chaas", "salad", "smoothie", "curd rice", "juice", "shikanji");
            case MOOD_POST_WORKOUT:
                return RecipeFilterHelper.matchesCategory(recipe, RecipeFilterHelper.CATEGORY_HIGH_PROTEIN);
            case MOOD_LATE_NIGHT:
                return totalTime > 0 && totalTime <= 15;
            default:
                return false;
        }
    }

    /** Produces a clean spoken readout script for unchecked grocery items grouped by aisle. */
    public static String formatAisleReadoutText(List<GroceryItemEntity> items) {
        List<GroceryItemEntity> unchecked = new ArrayList<>();
        if (items != null) {
            for (GroceryItemEntity g : items) {
                if (g != null && !g.isPurchased()) unchecked.add(g);
            }
        }
        if (unchecked.isEmpty()) return "Your grocery list is complete.";
        String grouped = GroceryMergeAndAisleHelper.formatGroceryListByAisle(
                unchecked, GroceryMergeAndAisleHelper.DEFAULT_AISLE_ORDER, false);
        return "Items to buy. " + grouped.replace("* ", "").replace(":\n", ": ").replace("\n", ", ");
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }
    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}
