// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Offline Indian and home cooking companion utilities: festival/vrat swaps,
 * tiffin combo builder, parallel thali timeline merger, ingredient substitute
 * finder, family mild spice adjustment, pressure cooker whistle counter,
 * soak/ferment horizon detection, leftover remix matcher, and tadka order card.
 */
public final class IndianKitchenCompanionUtil {

    public static final List<String> TADKA_ORDER_STEPS = Collections.unmodifiableList(Arrays.asList(
            "1. Heat ghee or oil gently on medium flame.",
            "2. Add whole spices (bay leaf, cardamom, cinnamon, cloves) until fragrant.",
            "3. Add mustard seeds or cumin seeds and let them crackle.",
            "4. Add hing (asafoetida) and curry leaves, stepping back from splatter.",
            "5. Add green chilies, ginger, and garlic; saute until raw smell fades.",
            "6. Lower flame or turn off before adding turmeric and red chili powder so they do not burn."
    ));

    private static final Map<String, List<String>> SUBSTITUTES = new LinkedHashMap<>();
    private static final Map<String, String> VRAT_SWAPS = new LinkedHashMap<>();
    private static final Map<String, List<String>> LEFTOVER_REMIXES = new LinkedHashMap<>();

    static {
        SUBSTITUTES.put("buttermilk", Arrays.asList("1 cup milk + 1 tbsp lemon juice (rest 5 mins)", "1/2 cup curd whisked with 1/2 cup water"));
        SUBSTITUTES.put("kasuri methi", Arrays.asList("Pinch of celery leaves + fennel powder", "Fresh fenugreek leaves finely chopped"));
        SUBSTITUTES.put("fresh cream", Arrays.asList("1/2 cup malai whisked smooth", "1/4 cup soaked cashew paste thinned with milk"));
        SUBSTITUTES.put("amchur", Arrays.asList("1 tsp lemon or lime juice per tsp amchur", "1/2 tsp tamarind pulp"));
        SUBSTITUTES.put("curd", Arrays.asList("Greek yogurt (1:1)", "Buttermilk reduced slightly for marinades"));
        SUBSTITUTES.put("ghee", Arrays.asList("Clarified unsalted butter", "Neutral oil plus a pinch of roasted cumin aroma"));
        SUBSTITUTES.put("paneer", Arrays.asList("Extra firm tofu pressed dry", "Halloumi (reduce added salt)"));
        SUBSTITUTES.put("coconut milk", Arrays.asList("Cashew cream thinned with warm water", "Full fat milk + 1 tbsp desiccated coconut"));
        SUBSTITUTES.put("jaggery", Arrays.asList("Dark brown sugar + pinch of cardamom", "Date syrup or coconut sugar"));
        SUBSTITUTES.put("cornstarch", Arrays.asList("Arrowroot powder (1:1)", "Rice flour for crisp frying"));
        SUBSTITUTES.put("egg", Arrays.asList("1 tbsp flaxseed meal + 3 tbsp warm water (baking)", "1/4 cup thick curd or mashed banana"));
        SUBSTITUTES.put("lemon", Arrays.asList("Lime juice (1:1)", "1/2 tsp amchur or kokum extract"));

        VRAT_SWAPS.put("salt", "Sendha namak (rock salt)");
        VRAT_SWAPS.put("wheat", "Singhara atta or kuttu atta");
        VRAT_SWAPS.put("atta", "Kuttu atta or rajgira atta");
        VRAT_SWAPS.put("rice", "Sama ke chawal (barnyard millet) or sabudana");
        VRAT_SWAPS.put("turmeric", "Skip during strict vrat or verify family tradition");
        VRAT_SWAPS.put("onion", "Omit for sattvic vrat cooking");
        VRAT_SWAPS.put("garlic", "Omit for sattvic vrat cooking");

        LEFTOVER_REMIXES.put("rice", Arrays.asList("Lemon Rice", "Vegetable Fried Rice", "Curd Rice", "Crispy Rice Cutlets"));
        LEFTOVER_REMIXES.put("dal", Arrays.asList("Dal Paratha", "Dal Dhokli", "Masoor Dal Soup with Tadka"));
        LEFTOVER_REMIXES.put("roti", Arrays.asList("Masala Roti Noodles", "Ghee Jaggery Churma", "Roti Quesadilla Wrap"));
        LEFTOVER_REMIXES.put("idli", Arrays.asList("Pepper Idli Fry", "Idli Upma", "Chilli Idli"));
        LEFTOVER_REMIXES.put("paneer", Arrays.asList("Paneer Bhurji Roll", "Paneer Stuffed Paratha", "Quick Paneer Fried Rice"));
        LEFTOVER_REMIXES.put("bread", Arrays.asList("Bread Poha", "Masala French Toast", "Bread Upma"));
    }

    private IndianKitchenCompanionUtil() {
    }

    public static List<String> findSubstitutes(String ingredient) {
        if (ingredient == null || ingredient.trim().isEmpty()) return Collections.emptyList();
        String lower = ingredient.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : SUBSTITUTES.entrySet()) {
            if (lower.contains(entry.getKey())) return new ArrayList<>(entry.getValue());
        }
        return Collections.emptyList();
    }

    public static List<String> findVratSubstitutions(String ingredients) {
        List<String> out = new ArrayList<>();
        if (ingredients == null || ingredients.trim().isEmpty()) return out;
        String lower = ingredients.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : VRAT_SWAPS.entrySet()) {
            if (lower.contains(entry.getKey())) {
                out.add(entry.getKey() + " -> " + entry.getValue());
            }
        }
        return out;
    }

    public static List<String> findLeftoverRemixes(String leftoverKeyword) {
        if (leftoverKeyword == null || leftoverKeyword.trim().isEmpty()) return Collections.emptyList();
        String lower = leftoverKeyword.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : LEFTOVER_REMIXES.entrySet()) {
            if (lower.contains(entry.getKey())) return new ArrayList<>(entry.getValue());
        }
        return Collections.emptyList();
    }

    /** Produces a gentle mild spice variant note for kids or sensitive palates. */
    public static String buildMildVariantNote(String ingredients) {
        if (ingredients == null || ingredients.trim().isEmpty()) return "No strong spice cues found.";
        String lower = ingredients.toLowerCase(Locale.ROOT);
        List<String> tips = new ArrayList<>();
        if (lower.contains("green chili") || lower.contains("green chilli") || lower.contains("mirch")) {
            tips.add("Halve green chilies and remove seeds before chopping.");
        }
        if (lower.contains("red chili") || lower.contains("red chilli") || lower.contains("lal mirch")) {
            tips.add("Swap spicy red chili powder with mild Kashmiri chili for color.");
        }
        if (lower.contains("black pepper") || lower.contains("pepper")) {
            tips.add("Add a pinch of pepper at the end after setting aside kids portions.");
        }
        if (lower.contains("garam masala")) {
            tips.add("Reduce garam masala to half and finish with a spoon of ghee or curd.");
        }
        return tips.isEmpty() ? "Recipe already looks mild." : String.join("\n", tips);
    }

    /** Detects long overnight soaking or fermentation cues (in hours). */
    public static int detectSoakOrFermentHours(String text) {
        if (text == null || text.trim().isEmpty()) return 0;
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("ferment") || lower.contains("idli batter") || lower.contains("dosa batter")) return 10;
        if (lower.contains("rajma") || lower.contains("chole") || lower.contains("chickpeas")) return 8;
        if (lower.contains("sprout")) return 12;
        if (lower.contains("set curd") || lower.contains("homemade curd")) return 6;
        if (lower.contains("soak overnight")) return 8;
        return 0;
    }

    /** Pairs one main, one breakfast/carb, and one side/snack into a morning tiffin combo. */
    public static List<RecipeEntity> buildTiffinCombo(List<RecipeEntity> recipes) {
        RecipeEntity main = null, carb = null, side = null;
        if (recipes != null) {
            for (RecipeEntity r : recipes) {
                if (r == null) continue;
                String cat = r.getCategory() == null ? "" : r.getCategory().toLowerCase(Locale.ROOT);
                if (main == null && cat.contains("main")) main = r;
                else if (carb == null && cat.contains("breakfast")) carb = r;
                else if (side == null && (cat.contains("side") || cat.contains("snack"))) side = r;
            }
        }
        List<RecipeEntity> combo = new ArrayList<>();
        if (main != null) combo.add(main);
        if (carb != null) combo.add(carb);
        if (side != null) combo.add(side);
        return combo;
    }

    /** Merges 2 to 3 dishes into a chronological timeline so everything finishes together. */
    public static List<String> buildParallelTimeline(List<RecipeEntity> dishes) {
        List<String> timeline = new ArrayList<>();
        if (dishes == null || dishes.isEmpty()) return timeline;
        int maxTotal = 0;
        for (RecipeEntity d : dishes) {
            if (d != null) {
                int total = Math.max(10, d.getPrepTimeMinutes() + d.getCookTimeMinutes());
                if (total > maxTotal) maxTotal = total;
            }
        }
        for (RecipeEntity d : dishes) {
            if (d == null) continue;
            int total = Math.max(10, d.getPrepTimeMinutes() + d.getCookTimeMinutes());
            int startOffset = Math.max(0, maxTotal - total);
            timeline.add(String.format(Locale.ROOT,
                    "T+%dm: Start %s (%dm total)", startOffset, d.getName(), total));
        }
        timeline.sort(String::compareTo);
        timeline.add(String.format(Locale.ROOT, "T+%dm: Serve everything hot together!", maxTotal));
        return timeline;
    }

    /** Interactive pressure cooker whistle counter for high contrast kitchen use. */
    public static final class WhistleCounter {
        private final int targetWhistles;
        private int currentWhistles;

        public WhistleCounter(int targetWhistles) {
            this.targetWhistles = Math.max(1, targetWhistles);
            this.currentWhistles = 0;
        }

        public int increment() {
            currentWhistles = Math.min(targetWhistles, currentWhistles + 1);
            return currentWhistles;
        }

        public void reset() {
            currentWhistles = 0;
        }

        public int getCurrent() { return currentWhistles; }
        public int getTarget() { return targetWhistles; }
        public boolean isDone() { return currentWhistles >= targetWhistles; }

        public String progressLabel() {
            return "Whistle " + currentWhistles + " of " + targetWhistles
                    + (isDone() ? " (Turn off flame)" : "");
        }
    }
}
