// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Infers common dietary labels from the ingredients listed for a recipe. */
public final class DietClassifierUtil {

    public static final String TAG_VEGETARIAN = "Vegetarian";
    public static final String TAG_VEGAN = "Vegan";
    public static final String TAG_GLUTEN_FREE = "Gluten-Free";
    public static final String TAG_DAIRY_FREE = "Dairy-Free";
    public static final String TAG_NUT_FREE = "Nut-Free";
    public static final String TAG_JAIN = "Jain";

    private static final String[] NON_VEGETARIAN = {
            "chicken", "turkey", "beef", "pork", "lamb", "mutton", "goat meat",
            "fish", "salmon", "tuna", "cod", "anchovy", "sardine", "seafood",
            "shrimp", "prawn", "crab", "lobster", "oyster", "clam", "mussel",
            "squid", "octopus", "egg", "eggs", "gelatin", "gelatine", "lard",
            "suet", "fish sauce", "oyster sauce", "shrimp paste", "anchovy paste",
            "meat broth", "chicken broth", "bone broth", "chicken stock", "beef stock"
    };

    private static final String[] VEGAN_BLOCKERS = {
            "paneer", "ghee", "butter", "cream", "cheese", "curd", "yogurt",
            "yoghurt", "honey", "whey", "casein", "lactose", "milk powder",
            "milk solids", "condensed milk", "evaporated milk"
    };

    private static final String[] GLUTEN_BLOCKERS = {
            "wheat", "atta", "maida", "bread", "pasta", "roti", "chapati", "naan",
            "barley", "rye", "semolina", "sooji", "rava", "bulgur", "couscous",
            "malt", "seitan", "breadcrumbs"
    };

    private static final String[] NUT_BLOCKERS = {
            "peanut", "peanuts", "groundnut", "groundnuts", "almond", "almonds",
            "badam", "cashew", "cashews", "kaju", "walnut", "walnuts", "pistachio",
            "pistachios", "hazelnut", "hazelnuts", "pecan", "pecans", "macadamia",
            "brazil nut", "pine nut", "mixed nuts", "nut butter"
    };

    private static final String[] JAIN_BLOCKERS = {
            "onion", "onions", "garlic", "potato", "potatoes", "carrot", "carrots",
            "beetroot", "radish", "turnip", "yam", "sweet potato", "ginger", "turmeric"
    };

    private static final String[] PLANT_MILK_INGREDIENTS = {
            "oat", "almond", "soy", "coconut", "cashew", "rice", "hemp"
    };

    private DietClassifierUtil() {
    }

    public static List<String> classify(RecipeEntity recipe) {
        return recipe == null ? Collections.emptyList()
                : classify(recipe.getName(), recipe.getIngredients());
    }

    public static List<String> classify(String name, String ingredients) {
        if (ingredients == null || ingredients.trim().isEmpty()) return Collections.emptyList();

        String text = ((name == null ? "" : name) + " " + ingredients).toLowerCase(Locale.ROOT);
        boolean vegetarian = !containsAny(text, NON_VEGETARIAN);
        boolean dairy = containsDairy(text);
        boolean vegan = vegetarian && !dairy && !containsAny(text, VEGAN_BLOCKERS);

        List<String> tags = new ArrayList<>();
        if (vegetarian) tags.add(TAG_VEGETARIAN);
        if (vegan) tags.add(TAG_VEGAN);
        if (!containsAny(text, GLUTEN_BLOCKERS)) tags.add(TAG_GLUTEN_FREE);
        if (!dairy) tags.add(TAG_DAIRY_FREE);
        if (!containsAny(text, NUT_BLOCKERS)) tags.add(TAG_NUT_FREE);
        if (vegetarian && !containsAny(text, JAIN_BLOCKERS)) tags.add(TAG_JAIN);
        return Collections.unmodifiableList(tags);
    }

    private static boolean containsDairy(String text) {
        if (containsAny(text, VEGAN_BLOCKERS)) return true;
        int fromIndex = 0;
        while (true) {
            int milkIndex = text.indexOf("milk", fromIndex);
            if (milkIndex < 0) return false;
            int end = milkIndex + "milk".length();
            if (isWordBoundary(text, milkIndex, end)) {
                int componentStart = Math.max(text.lastIndexOf(',', milkIndex),
                        Math.max(text.lastIndexOf('\n', milkIndex), text.lastIndexOf(';', milkIndex))) + 1;
                String component = text.substring(componentStart, end);
                boolean plantMilk = false;
                for (String ingredient : PLANT_MILK_INGREDIENTS) {
                    if (containsTerm(component, ingredient)) {
                        plantMilk = true;
                        break;
                    }
                }
                if (!plantMilk) return true;
            }
            fromIndex = end;
        }
    }

    private static boolean containsAny(String text, String[] terms) {
        for (String term : terms) {
            if (containsTerm(text, term)) return true;
        }
        return false;
    }

    private static boolean containsTerm(String text, String term) {
        int fromIndex = 0;
        while (true) {
            int index = text.indexOf(term, fromIndex);
            if (index < 0) return false;
            int end = index + term.length();
            if (isWordBoundary(text, index, end)) return true;
            fromIndex = index + 1;
        }
    }

    private static boolean isWordBoundary(String text, int start, int end) {
        return (start == 0 || !Character.isLetterOrDigit(text.charAt(start - 1)))
                && (end == text.length() || !Character.isLetterOrDigit(text.charAt(end)));
    }
}
