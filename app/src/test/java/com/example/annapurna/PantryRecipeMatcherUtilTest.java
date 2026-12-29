// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PantryRecipeMatcherUtilTest {

    @Test
    public void ranksReadyRecipesFirstAndIgnoresNegligibleSpices() {
        RecipeEntity omelette = new RecipeEntity("Masala Omelette", "Mom", "Breakfast", "");
        omelette.setIngredients("2 Eggs\n1 Onion\nSalt to taste\nWater");

        RecipeEntity paneerDish = new RecipeEntity("Paneer Curry", "Dadi", "Main Course", "");
        paneerDish.setIngredients("200g Paneer\n1 Onion\n2 Tomatoes\n1 cup Curd");

        PantryItemEntity eggs = new PantryItemEntity("Eggs", "6 pcs");
        eggs.setAvailable(true);
        PantryItemEntity onion = new PantryItemEntity("Onion", "1 kg");
        onion.setAvailable(true);
        PantryItemEntity dahi = new PantryItemEntity("Dahi", "500g");
        dahi.setAvailable(true);

        List<PantryRecipeMatcherUtil.RecipeMatch> matches = PantryRecipeMatcherUtil.matchRecipes(
                Arrays.asList(paneerDish, omelette), Arrays.asList(eggs, onion, dahi));

        assertEquals(2, matches.size());
        assertEquals("Masala Omelette", matches.get(0).recipe.getName());
        assertTrue(matches.get(0).isReadyToCook());
        assertEquals(100, matches.get(0).matchPercentage);

        // Dahi alias matches Curd via OfflineMacroEstimator
        assertEquals("Paneer Curry", matches.get(1).recipe.getName());
        assertFalse(matches.get(1).isReadyToCook());
        assertEquals(2, matches.get(1).matchedIngredients.size());
        assertEquals(2, matches.get(1).missingIngredients.size());
    }

    @Test
    public void handlesEmptyInputsSafely() {
        assertTrue(PantryRecipeMatcherUtil.matchRecipes(Collections.emptyList(), Collections.emptyList()).isEmpty());
    }
}
