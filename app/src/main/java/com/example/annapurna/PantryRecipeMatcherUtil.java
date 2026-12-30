// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reverse-matches available pantry items (or user-typed ingredients) against
 * recipes so users can immediately see what they can cook and which items
 * are missing.
 */
public final class PantryRecipeMatcherUtil {

    public static final class RecipeMatch {
        public final RecipeEntity recipe;
        public final List<String> matchedIngredients;
        public final List<String> missingIngredients;
        public final int totalCountableIngredients;
        public final int matchPercentage;

        public RecipeMatch(RecipeEntity recipe,
                           List<String> matchedIngredients,
                           List<String> missingIngredients,
                           int totalCountableIngredients) {
            this.recipe = recipe;
            this.matchedIngredients = Collections.unmodifiableList(matchedIngredients);
            this.missingIngredients = Collections.unmodifiableList(missingIngredients);
            this.totalCountableIngredients = totalCountableIngredients;
            this.matchPercentage = totalCountableIngredients > 0
                    ? (int) Math.round((matchedIngredients.size() * 100.0) / totalCountableIngredients)
                    : 0;
        }

        public boolean isReadyToCook() {
            return totalCountableIngredients > 0 && missingIngredients.isEmpty();
        }
    }

    private PantryRecipeMatcherUtil() {
    }

    /** Matches recipes against available pantry entities, ranked best match first. */
    public static List<RecipeMatch> matchRecipes(
            List<RecipeEntity> recipes,
            List<PantryItemEntity> availablePantry
    ) {
        List<String> pantryNames = new ArrayList<>();
        if (availablePantry != null) {
            for (PantryItemEntity item : availablePantry) {
                if (item != null && item.isAvailable()
                        && item.getName() != null && !item.getName().trim().isEmpty()) {
                    pantryNames.add(item.getName().trim());
                }
            }
        }
        return matchRecipesByNames(recipes, pantryNames);
    }

    /** Matches recipes against plain ingredient names, ranked by percentage then fewest missing. */
    public static List<RecipeMatch> matchRecipesByNames(
            List<RecipeEntity> recipes,
            List<String> availableNames
    ) {
        List<RecipeMatch> results = new ArrayList<>();
        if (recipes == null || recipes.isEmpty() || availableNames == null || availableNames.isEmpty()) {
            return results;
        }

        for (RecipeEntity recipe : recipes) {
            if (recipe == null || recipe.getIngredients() == null
                    || recipe.getIngredients().trim().isEmpty()) {
                continue;
            }
            List<String> matched = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            String[] lines = recipe.getIngredients().split("\\r?\\n");
            for (String raw : lines) {
                String trimmed = raw.trim().replaceFirst("^[•\\-*]+\\s*", "");
                if (trimmed.isEmpty()) continue;
                // Skip group headings like "For the tadka:" with no digits.
                if (trimmed.endsWith(":") && !containsDigit(trimmed)) continue;

                String normalized = PantryMatchIntelligenceUtil.cleanIngredientText(trimmed);
                if (OfflineMacroEstimator.isNegligibleIngredient(normalized)
                        || PantryMatchIntelligenceUtil.isOptionalOrGarnishLine(trimmed)) {
                    continue;
                }

                boolean found = false;
                List<String> alternatives = PantryMatchIntelligenceUtil.splitAlternatives(trimmed);
                for (String alt : alternatives) {
                    for (String pantryName : availableNames) {
                        if (PantryMatchIntelligenceUtil.ingredientsMatch(alt, pantryName, null)
                                || aliasesMatch(trimmed, pantryName)) {
                            found = true;
                            break;
                        }
                    }
                    if (found) break;
                }
                if (found) {
                    matched.add(trimmed);
                } else {
                    missing.add(trimmed);
                }
            }

            int total = matched.size() + missing.size();
            if (total > 0 && !matched.isEmpty()) {
                results.add(new RecipeMatch(recipe, matched, missing, total));
            }
        }

        results.sort((a, b) -> {
            int pctCmp = Integer.compare(b.matchPercentage, a.matchPercentage);
            if (pctCmp != 0) return pctCmp;
            int missCmp = Integer.compare(a.missingIngredients.size(), b.missingIngredients.size());
            if (missCmp != 0) return missCmp;
            String na = a.recipe.getName() != null ? a.recipe.getName() : "";
            String nb = b.recipe.getName() != null ? b.recipe.getName() : "";
            return na.compareToIgnoreCase(nb);
        });
        return results;
    }

    private static boolean aliasesMatch(String ingredientLine, String pantryName) {
        OfflineMacroEstimator.FoodProfile ingProfile =
                OfflineMacroEstimator.findFoodProfile(ingredientLine);
        OfflineMacroEstimator.FoodProfile panProfile =
                OfflineMacroEstimator.findFoodProfile(pantryName);
        return ingProfile != null && panProfile != null
                && ingProfile.canonicalName.equalsIgnoreCase(panProfile.canonicalName);
    }

    private static boolean containsDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) return true;
        }
        return false;
    }
}
