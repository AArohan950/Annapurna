// SPDX-License-Identifier: MIT
package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class DietClassifierUtilTest {

    @Test
    public void detectsCompatibleTagsFromIngredientKeywords() {
        List<String> tags = DietClassifierUtil.classify(
                "Lentil stew", "toor dal\n tomato\n olive oil");

        assertEquals(DietClassifierUtil.TAG_VEGETARIAN, tags.get(0));
        assertTrue(tags.contains(DietClassifierUtil.TAG_VEGAN));
        assertTrue(tags.contains(DietClassifierUtil.TAG_GLUTEN_FREE));
        assertTrue(tags.contains(DietClassifierUtil.TAG_DAIRY_FREE));
        assertTrue(tags.contains(DietClassifierUtil.TAG_NUT_FREE));
        assertTrue(tags.contains(DietClassifierUtil.TAG_JAIN));
    }

    @Test
    public void excludesTagsWhenIngredientsConflict() {
        List<String> tags = DietClassifierUtil.classify(
                "Chicken pasta", "chicken\nwheat pasta\ncream\nalmonds\nonion");

        assertFalse(tags.contains(DietClassifierUtil.TAG_VEGETARIAN));
        assertFalse(tags.contains(DietClassifierUtil.TAG_VEGAN));
        assertFalse(tags.contains(DietClassifierUtil.TAG_GLUTEN_FREE));
        assertFalse(tags.contains(DietClassifierUtil.TAG_DAIRY_FREE));
        assertFalse(tags.contains(DietClassifierUtil.TAG_NUT_FREE));
        assertFalse(tags.contains(DietClassifierUtil.TAG_JAIN));
    }

    @Test
    public void distinguishesEggplantAndPlantMilkFromAnimalIngredients() {
        List<String> tags = DietClassifierUtil.classify(
                "Eggplant curry", "eggplant\noat milk\ncoconut milk");

        assertTrue(tags.contains(DietClassifierUtil.TAG_VEGETARIAN));
        assertTrue(tags.contains(DietClassifierUtil.TAG_VEGAN));
        assertTrue(tags.contains(DietClassifierUtil.TAG_DAIRY_FREE));
    }

    @Test
    public void eggIngredientBlocksVegetarianVeganAndJainTags() {
        List<String> tags = DietClassifierUtil.classify("Omelette", "2 eggs\nsalt");

        assertFalse(tags.contains(DietClassifierUtil.TAG_VEGETARIAN));
        assertFalse(tags.contains(DietClassifierUtil.TAG_VEGAN));
        assertFalse(tags.contains(DietClassifierUtil.TAG_JAIN));
    }

    @Test
    public void requiresIngredientsAndHandlesNullRecipes() {
        assertEquals(Collections.emptyList(), DietClassifierUtil.classify(null));
        assertTrue(DietClassifierUtil.classify("Plain rice", "  ").isEmpty());
        assertTrue(DietClassifierUtil.classify(null, null).isEmpty());
    }
}
