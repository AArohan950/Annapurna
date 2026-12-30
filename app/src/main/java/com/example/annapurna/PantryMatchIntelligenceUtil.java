// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Advanced offline matching, ranking, quantity sufficiency, synonym resolution,
 * substitute aware matching, combo pairing, unlock recovery, and local preference
 * helpers for "What can I cook?" and "Cook with what is left".
 */
public final class PantryMatchIntelligenceUtil {

    public static final String PREFS_NAME = "annapurna_pantry_matcher_pro";
    private static final String KEY_CUSTOM_SYNONYMS = "custom_synonyms_v1";
    private static final String KEY_RECENT_COMBOS = "recent_combos_v1";
    private static final int MAX_RECENT_COMBOS = 5;
    private static final long DAY_MS = 86_400_000L;
    private static final int EXPIRING_SOON_DAYS = 5;
    private static final int RECENTLY_COOKED_DAYS = 3;

    public enum MissingBucket {
        ALL, READY, MISSING_1, MISSING_2, MISSING_3_PLUS
    }

    public enum SortMode {
        BEST_MATCH, FEWEST_MISSING, EXPIRING_FIRST, FASTEST_TIME, HIGHEST_PROTEIN
    }

    /** Options driving a single matching pass. */
    public static final class MatchOptions {
        public boolean allowSubstitutes;
        public boolean includeExpiringBoost = true;
        public boolean applyVarietyPenalty = true;
        public final Set<String> pinnedMustUse = new LinkedHashSet<>();
        public final Set<String> excludedIngredients = new LinkedHashSet<>();
        public final Map<String, String> customSynonyms = new LinkedHashMap<>();
        public String categoryFilter = "ALL";
        public int maxTotalMinutes = 0;
        public MissingBucket bucket = MissingBucket.ALL;
        public SortMode sortMode = SortMode.BEST_MATCH;
        public long nowMillis = System.currentTimeMillis();
    }

    /** Parsed numeric quantity normalized to g, ml, or count. */
    public static final class ParsedQty {
        public final double amount;
        public final String baseUnit; // "g", "ml", or "count"

        public ParsedQty(double amount, String baseUnit) {
            this.amount = amount;
            this.baseUnit = baseUnit;
        }
    }

    /** Rich audit details explaining how a recipe matched what is on hand. */
    public static final class RichRecipeMatch {
        public final RecipeEntity recipe;
        public final List<String> matchedFromPantry;
        public final List<String> matchedViaSwap;
        public final List<String> shortfallNotes;
        public final List<String> skippedOptional;
        public final List<String> missingIngredients;
        public final List<String> expiringItemsUsed;
        public final List<String> pinnedItemsUsed;
        public final int totalCountable;
        public final int matchPercentage;
        public final int weightedScore;
        public final int maxServableServings; // 0 means not capped or unknown
        public final boolean recentlyCooked;

        public RichRecipeMatch(
                RecipeEntity recipe,
                List<String> matchedFromPantry,
                List<String> matchedViaSwap,
                List<String> shortfallNotes,
                List<String> skippedOptional,
                List<String> missingIngredients,
                List<String> expiringItemsUsed,
                List<String> pinnedItemsUsed,
                int weightedMatched,
                int weightedTotal,
                int maxServableServings,
                boolean recentlyCooked
        ) {
            this.recipe = recipe;
            this.matchedFromPantry = Collections.unmodifiableList(matchedFromPantry);
            this.matchedViaSwap = Collections.unmodifiableList(matchedViaSwap);
            this.shortfallNotes = Collections.unmodifiableList(shortfallNotes);
            this.skippedOptional = Collections.unmodifiableList(skippedOptional);
            this.missingIngredients = Collections.unmodifiableList(missingIngredients);
            this.expiringItemsUsed = Collections.unmodifiableList(expiringItemsUsed);
            this.pinnedItemsUsed = Collections.unmodifiableList(pinnedItemsUsed);
            this.totalCountable = matchedFromPantry.size() + matchedViaSwap.size() + missingIngredients.size();
            int hitCount = matchedFromPantry.size() + matchedViaSwap.size();
            this.matchPercentage = this.totalCountable > 0
                    ? (int) Math.round((hitCount * 100.0) / this.totalCountable)
                    : 0;
            this.weightedScore = weightedTotal > 0
                    ? (int) Math.round((weightedMatched * 100.0) / weightedTotal)
                    : this.matchPercentage;
            this.maxServableServings = maxServableServings;
            this.recentlyCooked = recentlyCooked;
        }

        public boolean isReadyToCook() {
            return totalCountable > 0 && missingIngredients.isEmpty();
        }

        public int totalMatchedCount() {
            return matchedFromPantry.size() + matchedViaSwap.size();
        }

        public int totalTimeMinutes() {
            return Math.max(0, recipe.getPrepTimeMinutes()) + Math.max(0, recipe.getCookTimeMinutes());
        }
    }

    /** Pair of recipes that together consume leftover items. */
    public static final class ComboSuggestion {
        public final RecipeEntity first;
        public final RecipeEntity second;
        public final List<String> coveredTargets;

        public ComboSuggestion(RecipeEntity first, RecipeEntity second, List<String> coveredTargets) {
            this.first = first;
            this.second = second;
            this.coveredTargets = Collections.unmodifiableList(coveredTargets);
        }
    }

    /** Single missing ingredient that would unlock multiple additional recipes. */
    public static final class UnlockSuggestion {
        public final String ingredientName;
        public final int unlockedCount;

        public UnlockSuggestion(String ingredientName, int unlockedCount) {
            this.ingredientName = ingredientName;
            this.unlockedCount = unlockedCount;
        }
    }

    private static final Pattern QTY_PATTERN = Pattern.compile(
            "^\\s*(\\d+(?:\\s+\\d+/\\d+|/\\d+|\\.\\d+)?)\\s*([a-zA-Z]+)?\\b");

    private static final Pattern ALTERNATIVE_SPLIT = Pattern.compile(
            "\\s+(?:or|OR|Or)\\s+|\\s*/\\s*");

    private static final List<List<String>> SYNONYM_GROUPS = Arrays.asList(
            Arrays.asList("coriander", "dhania", "dhaniya", "kothimbir", "cilantro"),
            Arrays.asList("curd", "dahi", "yogurt", "yoghurt", "taak", "chaas"),
            Arrays.asList("brinjal", "eggplant", "baingan", "aubergine", "vangi"),
            Arrays.asList("capsicum", "bell pepper", "shimla mirch"),
            Arrays.asList("chickpea", "chickpeas", "chole", "kabuli chana", "chana"),
            Arrays.asList("okra", "bhindi", "ladyfinger", "ladies finger"),
            Arrays.asList("onion", "pyaz", "kanda", "shallot"),
            Arrays.asList("potato", "aloo", "batata"),
            Arrays.asList("tomato", "tamatar"),
            Arrays.asList("spinach", "palak"),
            Arrays.asList("fenugreek", "methi"),
            Arrays.asList("cumin", "jeera"),
            Arrays.asList("turmeric", "haldi"),
            Arrays.asList("ginger", "adrak", "adarak"),
            Arrays.asList("garlic", "lehsun", "lasun"),
            Arrays.asList("gram flour", "besan", "chickpea flour"),
            Arrays.asList("whole wheat flour", "atta", "gehun atta", "wheat flour"),
            Arrays.asList("all purpose flour", "maida", "plain flour", "refined flour"),
            Arrays.asList("semolina", "suji", "sooji", "rava"),
            Arrays.asList("flattened rice", "poha", "aval", "chiwda"),
            Arrays.asList("butter", "makhan"),
            Arrays.asList("cream", "fresh cream", "malai"),
            Arrays.asList("mint", "pudina"),
            Arrays.asList("green chili", "green chilli", "hari mirch"),
            Arrays.asList("red chili", "red chilli", "lal mirch"),
            Arrays.asList("cauliflower", "gobi", "gobhi", "phool gobi"),
            Arrays.asList("peas", "green peas", "matar"),
            Arrays.asList("bottle gourd", "lauki", "doodhi", "ghiya"),
            Arrays.asList("ridge gourd", "turai", "tori"),
            Arrays.asList("moong", "mung", "moong dal", "green gram"),
            Arrays.asList("masoor", "masoor dal", "red lentil"),
            Arrays.asList("toor", "toor dal", "arhar", "arhar dal", "pigeon pea"),
            Arrays.asList("rajma", "kidney beans", "kidney bean"),
            Arrays.asList("curry leaves", "kadhi patta", "kadi patta", "karipatta"),
            Arrays.asList("mustard seeds", "rai", "sarson"),
            Arrays.asList("asafoetida", "hing"),
            Arrays.asList("jaggery", "gur", "gud"),
            Arrays.asList("clarified butter", "ghee"),
            Arrays.asList("cottage cheese", "paneer"),
            Arrays.asList("rice", "chawal", "basmati", "basmati rice"),
            Arrays.asList("egg", "eggs", "anda")
    );

    private static final Map<String, List<String>> COMPOUND_PARTS = new LinkedHashMap<>();
    static {
        COMPOUND_PARTS.put("ginger garlic paste", Arrays.asList("ginger", "garlic"));
        COMPOUND_PARTS.put("adrak lehsun paste", Arrays.asList("ginger", "garlic"));
        COMPOUND_PARTS.put("onion tomato paste", Arrays.asList("onion", "tomato"));
        COMPOUND_PARTS.put("chilli garlic paste", Arrays.asList("chili", "garlic"));
    }

    private static final Map<String, List<String>> VERIFIED_SWAPS = new LinkedHashMap<>();
    static {
        VERIFIED_SWAPS.put("ghee", Arrays.asList("butter", "oil"));
        VERIFIED_SWAPS.put("butter", Arrays.asList("ghee", "oil"));
        VERIFIED_SWAPS.put("lemon", Arrays.asList("lime", "amchur", "vinegar"));
        VERIFIED_SWAPS.put("lime", Arrays.asList("lemon", "amchur", "vinegar"));
        VERIFIED_SWAPS.put("cream", Arrays.asList("malai", "cashew", "milk"));
        VERIFIED_SWAPS.put("curd", Arrays.asList("yogurt", "buttermilk"));
        VERIFIED_SWAPS.put("paneer", Arrays.asList("tofu", "halloumi"));
        VERIFIED_SWAPS.put("buttermilk", Arrays.asList("curd", "milk"));
        VERIFIED_SWAPS.put("jaggery", Arrays.asList("sugar", "honey", "dates"));
        VERIFIED_SWAPS.put("cornstarch", Arrays.asList("rice flour", "arrowroot"));
        VERIFIED_SWAPS.put("coconut milk", Arrays.asList("milk", "cashew"));
        VERIFIED_SWAPS.put("egg", Arrays.asList("flaxseed", "banana", "curd"));
        VERIFIED_SWAPS.put("kasuri methi", Arrays.asList("methi", "fenugreek"));
    }

    private static final Set<String> MINOR_STAPLES = new HashSet<>(Arrays.asList(
            "salt", "water", "oil", "pepper", "black pepper", "turmeric", "haldi",
            "chili", "chilli", "red chili", "red chilli", "cumin", "jeera", "mustard",
            "mustard seeds", "rai", "hing", "asafoetida", "garam masala", "coriander powder",
            "dhania powder", "sugar", "curry leaves", "bay leaf", "cloves", "cardamom",
            "cinnamon", "kasuri methi", "chat masala", "chaat masala", "amchur"
    ));

    private static final Set<String> CORE_INGREDIENTS = new HashSet<>(Arrays.asList(
            "paneer", "chicken", "egg", "eggs", "fish", "prawns", "mutton", "rice", "dal",
            "toor dal", "moong dal", "masoor dal", "chana", "chole", "rajma", "potato",
            "aloo", "spinach", "palak", "cauliflower", "gobi", "brinjal", "baingan",
            "okra", "bhindi", "mushroom", "bread", "pasta", "noodles", "poha", "suji",
            "rava", "besan", "atta", "maida", "oats", "quinoa", "tofu", "soy", "soya"
    ));

    private PantryMatchIntelligenceUtil() {
    }

    /** True for optional, garnish, serving, or dusting lines that should not block readiness. */
    public static boolean isOptionalOrGarnishLine(@Nullable String rawLine) {
        if (rawLine == null) return true;
        String lower = rawLine.trim().toLowerCase(Locale.ROOT);
        if (lower.isEmpty()) return true;
        return lower.contains("(optional)")
                || lower.contains("optional:")
                || lower.endsWith("optional")
                || lower.contains("for garnish")
                || lower.contains("to garnish")
                || lower.contains("garnish with")
                || lower.contains("to serve")
                || lower.contains("for serving")
                || lower.contains("for dusting")
                || lower.contains("for sprinkling")
                || lower.contains("as needed for garnish")
                || lower.contains("to taste");
    }

    /** Splits alternative expressions like "2 tbsp ghee or oil" or "curd / yogurt". */
    @NonNull
    public static List<String> splitAlternatives(@Nullable String ingredientLine) {
        if (ingredientLine == null || ingredientLine.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String cleaned = cleanIngredientText(ingredientLine);
        if (cleaned.isEmpty()) {
            return Collections.singletonList(ingredientLine.trim());
        }
        // Avoid splitting pure fractions like "1/2 cup milk".
        String[] parts = ALTERNATIVE_SPLIT.split(cleaned);
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            String trimmed = p.trim();
            if (!trimmed.isEmpty() && !trimmed.matches("^\\d+$")) {
                out.add(trimmed);
            }
        }
        return out.isEmpty() ? Collections.singletonList(cleaned) : out;
    }

    /** Strips bullet, leading quantity, unit, and common prep modifiers to isolate the name. */
    @NonNull
    public static String cleanIngredientText(@Nullable String rawLine) {
        if (rawLine == null) return "";
        String s = rawLine.trim().replaceFirst("^[•\\-*]+\\s*", "");
        s = OfflineMacroEstimator.normalizeSpokenQuantities(s);
        // Strip leading quantity + optional common unit.
        Matcher m = QTY_PATTERN.matcher(s);
        if (m.find()) {
            String rest = s.substring(m.end()).trim();
            String rawUnit = m.group(2);
            String unit = rawUnit != null ? rawUnit.toLowerCase(Locale.ROOT) : "";
            if (!unit.isEmpty() && !isKnownUnit(unit)) {
                rest = (unit + " " + rest).trim();
            }
            if (!rest.isEmpty()) {
                s = rest;
            }
        }
        s = s.replaceAll("\\([^)]*\\)", " ").trim();
        s = OfflineMacroEstimator.stripModifiers(s);
        s = s.replaceAll("[^\\p{L}\\p{N}\\s/]", " ").replaceAll("\\s+", " ").trim();
        return s.toLowerCase(Locale.ROOT);
    }

    /** Parses a leading numeric amount and converts common units into g, ml, or count. */
    @Nullable
    public static ParsedQty parseQuantity(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String s = OfflineMacroEstimator.normalizeSpokenQuantities(raw.trim().toLowerCase(Locale.ROOT));
        s = s.replaceFirst("^[•\\-*]+\\s*", "");
        Matcher m = QTY_PATTERN.matcher(s);
        if (!m.find()) return null;
        double value = parseFractionOrDouble(m.group(1));
        if (value <= 0.0) return null;
        String unit = m.group(2) != null ? m.group(2).toLowerCase(Locale.ROOT) : "";
        switch (unit) {
            case "kg":
            case "kgs":
            case "kilogram":
            case "kilograms":
                return new ParsedQty(value * 1000.0, "g");
            case "g":
            case "gm":
            case "gms":
            case "gram":
            case "grams":
                return new ParsedQty(value, "g");
            case "l":
            case "lt":
            case "ltr":
            case "liter":
            case "litre":
            case "liters":
            case "litres":
                return new ParsedQty(value * 1000.0, "ml");
            case "ml":
                return new ParsedQty(value, "ml");
            case "cup":
            case "cups":
                return new ParsedQty(value * 240.0, "ml");
            case "katori":
                return new ParsedQty(value * 150.0, "ml");
            case "tbsp":
            case "tablespoon":
            case "tablespoons":
                return new ParsedQty(value * 15.0, "ml");
            case "tsp":
            case "teaspoon":
            case "teaspoons":
                return new ParsedQty(value * 5.0, "ml");
            case "oz":
                return new ParsedQty(value * 28.35, "g");
            case "lb":
            case "lbs":
                return new ParsedQty(value * 453.6, "g");
            case "dozen":
                return new ParsedQty(value * 12.0, "count");
            case "pc":
            case "pcs":
            case "piece":
            case "pieces":
            case "clove":
            case "cloves":
            case "slice":
            case "slices":
            case "pack":
            case "packet":
            case "":
                return new ParsedQty(value, "count");
            default:
                return new ParsedQty(value, "count");
        }
    }

    /** Formats a normalized quantity concisely for shortfall hints. */
    @NonNull
    public static String formatQty(@NonNull ParsedQty qty) {
        if ("g".equals(qty.baseUnit)) {
            if (qty.amount >= 1000.0 && Math.abs(qty.amount % 1000.0) < 1.0) {
                return String.format(Locale.ROOT, "%.0fkg", qty.amount / 1000.0);
            }
            return String.format(Locale.ROOT, "%.0fg", qty.amount);
        }
        if ("ml".equals(qty.baseUnit)) {
            if (qty.amount >= 1000.0 && Math.abs(qty.amount % 1000.0) < 1.0) {
                return String.format(Locale.ROOT, "%.0fL", qty.amount / 1000.0);
            }
            return String.format(Locale.ROOT, "%.0fml", qty.amount);
        }
        if (Math.abs(qty.amount - Math.rint(qty.amount)) < 0.05) {
            return String.format(Locale.ROOT, "%.0f", qty.amount);
        }
        return String.format(Locale.ROOT, "%.1f", qty.amount);
    }

    /** Returns true when two ingredient phrases match directly, by synonym, profile, compound, or small typo. */
    public static boolean ingredientsMatch(
            @Nullable String ingredientPhrase,
            @Nullable String availablePhrase,
            @Nullable Map<String, String> customSynonyms
    ) {
        if (ingredientPhrase == null || availablePhrase == null) return false;
        String ingClean = cleanIngredientText(ingredientPhrase);
        String panClean = cleanIngredientText(availablePhrase);
        if (ingClean.isEmpty() || panClean.isEmpty()) return false;

        if (RecipeScalerUtil.matchesPantryItem(ingredientPhrase, availablePhrase)) {
            return true;
        }
        if (RecipeScalerUtil.matchesPantryItem(ingClean, panClean)
                || RecipeScalerUtil.matchesPantryItem(panClean, ingClean)) {
            return true;
        }
        if (aliasesMatch(ingredientPhrase, availablePhrase)) {
            return true;
        }
        if (synonymsMatch(ingClean, panClean, customSynonyms)) {
            return true;
        }
        if (compoundsMatch(ingClean, panClean)) {
            return true;
        }
        return fuzzyWordMatch(ingClean, panClean);
    }

    /** Checks verified offline substitutes when substitute aware mode is turned on. */
    @Nullable
    public static String findSubstituteMatch(
            @Nullable String ingredientPhrase,
            @NonNull List<String> availableNames
    ) {
        if (ingredientPhrase == null || availableNames.isEmpty()) return null;
        String ingClean = cleanIngredientText(ingredientPhrase);
        if (ingClean.isEmpty()) return null;

        for (Map.Entry<String, List<String>> entry : VERIFIED_SWAPS.entrySet()) {
            if (ingClean.contains(entry.getKey())) {
                for (String sub : entry.getValue()) {
                    for (String avail : availableNames) {
                        if (ingredientsMatch(sub, avail, null)) {
                            return avail;
                        }
                    }
                }
            }
        }
        List<String> companionSubs = IndianKitchenCompanionUtil.findSubstitutes(ingClean);
        for (String desc : companionSubs) {
            String descLower = desc.toLowerCase(Locale.ROOT);
            for (String avail : availableNames) {
                String ac = cleanIngredientText(avail);
                if (!ac.isEmpty() && ac.length() >= 3 && descLower.contains(ac)) {
                    return avail;
                }
            }
        }
        return null;
    }

    /** Runs the full upgraded matching, filtering, weighting, expiry boost, and sorting pipeline. */
    @NonNull
    public static List<RichRecipeMatch> matchAdvanced(
            @Nullable List<RecipeEntity> recipes,
            @Nullable List<PantryItemEntity> pantryEntities,
            @Nullable List<String> extraAvailableNames,
            @Nullable MatchOptions options
    ) {
        if (recipes == null || recipes.isEmpty()) return Collections.emptyList();
        MatchOptions opts = options != null ? options : new MatchOptions();

        List<String> allAvailableNames = new ArrayList<>();
        Map<String, ParsedQty> pantryQuantities = new LinkedHashMap<>();
        Set<String> expiringNames = new LinkedHashSet<>();

        if (pantryEntities != null) {
            for (PantryItemEntity item : pantryEntities) {
                if (item == null || !item.isAvailable() || item.getName() == null) continue;
                String name = item.getName().trim();
                if (name.isEmpty()) continue;
                if (isExcluded(name, opts.excludedIngredients)) continue;
                allAvailableNames.add(name);
                ParsedQty pq = parseQuantity(item.getQuantity());
                if (pq != null) {
                    String key = cleanIngredientText(name);
                    if (!key.isEmpty()) {
                        ParsedQty existing = pantryQuantities.get(key);
                        if (existing != null && existing.baseUnit.equals(pq.baseUnit)) {
                            pantryQuantities.put(key, new ParsedQty(existing.amount + pq.amount, existing.baseUnit));
                        } else if (existing == null) {
                            pantryQuantities.put(key, pq);
                        }
                    }
                }
                Long exp = item.getExpiryDateMillis();
                if (exp != null && exp > 0L) {
                    long daysLeft = (exp - opts.nowMillis) / DAY_MS;
                    if (daysLeft >= -1 && daysLeft <= EXPIRING_SOON_DAYS) {
                        expiringNames.add(name);
                    }
                }
            }
        }
        if (extraAvailableNames != null) {
            for (String extra : extraAvailableNames) {
                if (extra == null) continue;
                String trimmed = extra.trim();
                if (!trimmed.isEmpty() && !isExcluded(trimmed, opts.excludedIngredients)) {
                    allAvailableNames.add(trimmed);
                }
            }
        }
        if (allAvailableNames.isEmpty()) {
            return Collections.emptyList();
        }

        List<RichRecipeMatch> results = new ArrayList<>();
        for (RecipeEntity recipe : recipes) {
            if (recipe == null || recipe.getIngredients() == null
                    || recipe.getIngredients().trim().isEmpty()) {
                continue;
            }
            if (!matchesCategoryFilter(recipe, opts.categoryFilter)) continue;
            if (opts.maxTotalMinutes > 0) {
                int totalMins = Math.max(0, recipe.getPrepTimeMinutes())
                        + Math.max(0, recipe.getCookTimeMinutes());
                if (totalMins > 0 && totalMins > opts.maxTotalMinutes) {
                    continue;
                }
            }

            List<String> matchedPantry = new ArrayList<>();
            List<String> matchedSwap = new ArrayList<>();
            List<String> shortfalls = new ArrayList<>();
            List<String> skippedOptional = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            Set<String> expiringUsed = new LinkedHashSet<>();
            Set<String> pinnedUsed = new LinkedHashSet<>();

            int weightedMatched = 0;
            int weightedTotal = 0;
            double limitingRatio = 1.0;

            String[] lines = recipe.getIngredients().split("\\r?\\n");
            for (String raw : lines) {
                String trimmed = raw.trim().replaceFirst("^[•\\-*]+\\s*", "");
                if (trimmed.isEmpty()) continue;
                if (trimmed.endsWith(":") && !containsDigit(trimmed)) continue;

                String cleaned = cleanIngredientText(trimmed);
                if (OfflineMacroEstimator.isNegligibleIngredient(cleaned)) {
                    continue;
                }
                if (isOptionalOrGarnishLine(trimmed)) {
                    skippedOptional.add(trimmed);
                    continue;
                }

                int weight = ingredientWeight(cleaned);
                weightedTotal += weight;

                List<String> alternatives = splitAlternatives(trimmed);
                String matchedAvailName = null;
                for (String alt : alternatives) {
                    for (String avail : allAvailableNames) {
                        if (ingredientsMatch(alt, avail, opts.customSynonyms)) {
                            matchedAvailName = avail;
                            break;
                        }
                    }
                    if (matchedAvailName != null) break;
                }

                if (matchedAvailName != null) {
                    matchedPantry.add(trimmed);
                    weightedMatched += weight;

                    // Track expiring and pinned hits.
                    for (String exp : expiringNames) {
                        for (String alt : alternatives) {
                            if (ingredientsMatch(alt, exp, opts.customSynonyms)) {
                                expiringUsed.add(exp);
                                break;
                            }
                        }
                    }
                    for (String pin : opts.pinnedMustUse) {
                        for (String alt : alternatives) {
                            if (ingredientsMatch(alt, pin, opts.customSynonyms)) {
                                pinnedUsed.add(pin);
                                break;
                            }
                        }
                    }

                    // Quantity sufficiency and maximum servable batch calculation.
                    ParsedQty needQty = parseQuantity(trimmed);
                    ParsedQty haveQty = pantryQuantities.get(cleanIngredientText(matchedAvailName));
                    if (needQty != null && haveQty != null && needQty.baseUnit.equals(haveQty.baseUnit)) {
                        if (haveQty.amount + 0.01 < needQty.amount) {
                            double ratio = Math.max(0.0, haveQty.amount / needQty.amount);
                            if (ratio < limitingRatio) {
                                limitingRatio = ratio;
                            }
                            shortfalls.add(matchedAvailName + ": have " + formatQty(haveQty)
                                    + ", need " + formatQty(needQty));
                        }
                    }
                } else if (opts.allowSubstitutes) {
                    String swapName = null;
                    for (String alt : alternatives) {
                        swapName = findSubstituteMatch(alt, allAvailableNames);
                        if (swapName != null) break;
                    }
                    if (swapName != null) {
                        matchedSwap.add(trimmed + " -> " + swapName);
                        weightedMatched += weight;
                    } else {
                        missing.add(trimmed);
                    }
                } else {
                    missing.add(trimmed);
                }
            }

            if (matchedPantry.isEmpty() && matchedSwap.isEmpty()) continue;

            // Rescue mode: keep only recipes using ALL pinned must-use ingredients.
            if (!opts.pinnedMustUse.isEmpty() && pinnedUsed.size() < opts.pinnedMustUse.size()) {
                continue;
            }

            int baseServings = recipe.getServings();
            int maxServable = 0;
            if (limitingRatio < 0.99 && baseServings > 1) {
                maxServable = Math.max(1, (int) Math.floor(baseServings * limitingRatio));
            }

            boolean recentlyCooked = opts.applyVarietyPenalty
                    && recipe.getLastCookedAtMillis() > 0L
                    && (opts.nowMillis - recipe.getLastCookedAtMillis()) <= (RECENTLY_COOKED_DAYS * DAY_MS);

            RichRecipeMatch match = new RichRecipeMatch(
                    recipe,
                    matchedPantry,
                    matchedSwap,
                    shortfalls,
                    skippedOptional,
                    missing,
                    new ArrayList<>(expiringUsed),
                    new ArrayList<>(pinnedUsed),
                    weightedMatched,
                    weightedTotal,
                    maxServable,
                    recentlyCooked
            );

            if (matchesBucket(match, opts.bucket)) {
                results.add(match);
            }
        }

        sortMatches(results, opts);
        return results;
    }

    /** Finds up to 3 pairs of vault recipes that together consume multiple target leftovers. */
    @NonNull
    public static List<ComboSuggestion> findComboPairs(
            @Nullable List<RecipeEntity> recipes,
            @Nullable List<String> targetLeftovers,
            @Nullable Map<String, String> customSynonyms
    ) {
        if (recipes == null || recipes.size() < 2
                || targetLeftovers == null || targetLeftovers.size() < 2) {
            return Collections.emptyList();
        }
        Map<Integer, Set<String>> coverage = new HashMap<>();
        List<RecipeEntity> candidates = new ArrayList<>();
        for (RecipeEntity r : recipes) {
            if (r == null || r.getIngredients() == null) continue;
            Set<String> hit = new LinkedHashSet<>();
            String[] lines = r.getIngredients().split("\\r?\\n");
            for (String target : targetLeftovers) {
                for (String line : lines) {
                    if (ingredientsMatch(line, target, customSynonyms)) {
                        hit.add(target);
                        break;
                    }
                }
            }
            if (!hit.isEmpty() && hit.size() < targetLeftovers.size()) {
                coverage.put(r.getId(), hit);
                candidates.add(r);
            }
        }

        List<ComboSuggestion> combos = new ArrayList<>();
        int cap = Math.min(candidates.size(), 25);
        for (int i = 0; i < cap; i++) {
            for (int j = i + 1; j < cap; j++) {
                RecipeEntity a = candidates.get(i);
                RecipeEntity b = candidates.get(j);
                Set<String> setA = coverage.get(a.getId());
                Set<String> setB = coverage.get(b.getId());
                if (setA == null || setB == null) continue;
                Set<String> union = new LinkedHashSet<>(setA);
                union.addAll(setB);
                if (union.size() >= targetLeftovers.size()) {
                    combos.add(new ComboSuggestion(a, b, new ArrayList<>(union)));
                }
                if (combos.size() >= 3) {
                    return combos;
                }
            }
        }
        return combos;
    }

    /** Suggests top 3 single missing ingredients that unlock the most additional ready recipes. */
    @NonNull
    public static List<UnlockSuggestion> suggestTopUnlockIngredients(
            @Nullable List<RichRecipeMatch> allMatches,
            int maxSuggestions
    ) {
        if (allMatches == null || allMatches.isEmpty()) return Collections.emptyList();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (RichRecipeMatch m : allMatches) {
            if (m.missingIngredients.size() == 1 || m.missingIngredients.size() == 2) {
                for (String miss : m.missingIngredients) {
                    String clean = cleanIngredientText(miss);
                    if (clean.isEmpty() || clean.length() < 2) continue;
                    // Use the first alternative so "ghee or oil" reads cleanly.
                    List<String> alts = splitAlternatives(clean);
                    String key = alts.isEmpty() ? clean : alts.get(0);
                    Integer prev = counts.get(key);
                    counts.put(key, (prev != null ? prev : 0) + 1);
                }
            }
        }
        List<UnlockSuggestion> list = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            list.add(new UnlockSuggestion(e.getKey(), e.getValue()));
        }
        list.sort((a, b) -> {
            int c = Integer.compare(b.unlockedCount, a.unlockedCount);
            return c != 0 ? c : a.ingredientName.compareToIgnoreCase(b.ingredientName);
        });
        return list.size() > maxSuggestions ? list.subList(0, maxSuggestions) : list;
    }

    /** Parses comma, newline, semicolon, or WhatsApp bulleted freeform ingredient text. */
    @NonNull
    public static List<String> parseFreeformIngredientList(@Nullable String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) return Collections.emptyList();
        String[] tokens = rawText.split("[,;\\r\\n]+");
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String tok : tokens) {
            String cleaned = tok.trim()
                    .replaceFirst("^[•\\-*\\d.)]+\\s*", "")
                    .replaceFirst("^(?:and|with)\\s+", "");
            if (!cleaned.isEmpty() && cleaned.length() >= 2 && cleaned.length() <= 48) {
                unique.add(cleaned);
            }
        }
        return new ArrayList<>(unique);
    }

    // ---- Local preferences for custom synonyms and recent fridge searches ----

    public static Map<String, String> loadCustomSynonyms(@Nullable Context context) {
        Map<String, String> map = new LinkedHashMap<>();
        if (context == null) return map;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_CUSTOM_SYNONYMS, "");
        if (raw.isEmpty()) return map;
        for (String line : raw.split("\\n")) {
            int eq = line.indexOf('=');
            if (eq > 0 && eq < line.length() - 1) {
                String k = line.substring(0, eq).trim().toLowerCase(Locale.ROOT);
                String v = line.substring(eq + 1).trim().toLowerCase(Locale.ROOT);
                if (!k.isEmpty() && !v.isEmpty()) {
                    map.put(k, v);
                }
            }
        }
        return map;
    }

    public static void saveCustomSynonym(
            @Nullable Context context, @Nullable String alias, @Nullable String canonical) {
        if (context == null || alias == null || canonical == null) return;
        String k = alias.trim().toLowerCase(Locale.ROOT);
        String v = canonical.trim().toLowerCase(Locale.ROOT);
        if (k.isEmpty() || v.isEmpty() || k.equals(v)) return;
        Map<String, String> map = loadCustomSynonyms(context);
        map.put(k, v);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_CUSTOM_SYNONYMS, sb.toString()).apply();
    }

    public static List<String> loadRecentCombos(@Nullable Context context) {
        List<String> out = new ArrayList<>();
        if (context == null) return out;
        String raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_RECENT_COMBOS, "");
        if (raw.isEmpty()) return out;
        for (String line : raw.split("\\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) out.add(trimmed);
        }
        return out;
    }

    public static void recordRecentCombo(@Nullable Context context, @Nullable String comboText) {
        if (context == null || comboText == null) return;
        String normalized = comboText.trim();
        if (normalized.isEmpty()) return;
        List<String> list = loadRecentCombos(context);
        list.removeIf(item -> item.equalsIgnoreCase(normalized));
        list.add(0, normalized);
        if (list.size() > MAX_RECENT_COMBOS) {
            list = new ArrayList<>(list.subList(0, MAX_RECENT_COMBOS));
        }
        StringBuilder sb = new StringBuilder();
        for (String item : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(item);
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_RECENT_COMBOS, sb.toString()).apply();
    }

    // ---- Internal helpers ----

    private static void sortMatches(List<RichRecipeMatch> results, MatchOptions opts) {
        results.sort((a, b) -> {
            // Always bubble expiring items to top when EXPIRING_FIRST is selected.
            if (opts.sortMode == SortMode.EXPIRING_FIRST) {
                int expCmp = Integer.compare(b.expiringItemsUsed.size(), a.expiringItemsUsed.size());
                if (expCmp != 0) return expCmp;
            } else if (opts.sortMode == SortMode.FEWEST_MISSING) {
                int mCmp = Integer.compare(a.missingIngredients.size(), b.missingIngredients.size());
                if (mCmp != 0) return mCmp;
            } else if (opts.sortMode == SortMode.FASTEST_TIME) {
                int ta = a.totalTimeMinutes() > 0 ? a.totalTimeMinutes() : Integer.MAX_VALUE;
                int tb = b.totalTimeMinutes() > 0 ? b.totalTimeMinutes() : Integer.MAX_VALUE;
                int tCmp = Integer.compare(ta, tb);
                if (tCmp != 0) return tCmp;
            } else if (opts.sortMode == SortMode.HIGHEST_PROTEIN) {
                double pa = parseLeadingDouble(a.recipe.getProtein());
                double pb = parseLeadingDouble(b.recipe.getProtein());
                int pCmp = Double.compare(pb, pa);
                if (pCmp != 0) return pCmp;
            }

            // Default composite tie breaking: ready first, expiring boost, weighted score, freshness.
            int readyCmp = Boolean.compare(b.isReadyToCook(), a.isReadyToCook());
            if (readyCmp != 0) return readyCmp;

            int scoreA = a.weightedScore
                    + (opts.includeExpiringBoost ? a.expiringItemsUsed.size() * 12 : 0)
                    - (a.recentlyCooked ? 15 : 0);
            int scoreB = b.weightedScore
                    + (opts.includeExpiringBoost ? b.expiringItemsUsed.size() * 12 : 0)
                    - (b.recentlyCooked ? 15 : 0);
            int sCmp = Integer.compare(scoreB, scoreA);
            if (sCmp != 0) return sCmp;

            int pctCmp = Integer.compare(b.matchPercentage, a.matchPercentage);
            if (pctCmp != 0) return pctCmp;

            int missCmp = Integer.compare(a.missingIngredients.size(), b.missingIngredients.size());
            if (missCmp != 0) return missCmp;

            String na = a.recipe.getName() != null ? a.recipe.getName() : "";
            String nb = b.recipe.getName() != null ? b.recipe.getName() : "";
            return na.compareToIgnoreCase(nb);
        });
    }

    private static boolean matchesBucket(RichRecipeMatch match, MissingBucket bucket) {
        if (bucket == null || bucket == MissingBucket.ALL) return true;
        int miss = match.missingIngredients.size();
        switch (bucket) {
            case READY:
                return match.isReadyToCook();
            case MISSING_1:
                return miss == 1;
            case MISSING_2:
                return miss == 2;
            case MISSING_3_PLUS:
                return miss >= 3;
            default:
                return true;
        }
    }

    private static boolean matchesCategoryFilter(RecipeEntity recipe, @Nullable String category) {
        if (category == null || category.isEmpty() || "ALL".equalsIgnoreCase(category)) {
            return true;
        }
        String rCat = recipe.getCategory() != null ? recipe.getCategory().trim() : "";
        return rCat.equalsIgnoreCase(category.trim());
    }

    private static int ingredientWeight(String cleaned) {
        for (String core : CORE_INGREDIENTS) {
            if (cleaned.contains(core)) return 3;
        }
        for (String staple : MINOR_STAPLES) {
            if (cleaned.equals(staple) || cleaned.endsWith(" " + staple)) return 1;
        }
        return 2;
    }

    private static boolean isExcluded(String name, Set<String> excluded) {
        if (excluded == null || excluded.isEmpty()) return false;
        String lower = cleanIngredientText(name);
        for (String ex : excluded) {
            if (lower.equals(cleanIngredientText(ex))) return true;
        }
        return false;
    }

    private static boolean aliasesMatch(String ingredientLine, String pantryName) {
        OfflineMacroEstimator.FoodProfile ingProfile =
                OfflineMacroEstimator.findFoodProfile(ingredientLine);
        OfflineMacroEstimator.FoodProfile panProfile =
                OfflineMacroEstimator.findFoodProfile(pantryName);
        return ingProfile != null && panProfile != null
                && ingProfile.canonicalName.equalsIgnoreCase(panProfile.canonicalName);
    }

    private static boolean synonymsMatch(
            String ingClean, String panClean, @Nullable Map<String, String> customSynonyms) {
        if (customSynonyms != null && !customSynonyms.isEmpty()) {
            String mappedIng = customSynonyms.get(ingClean);
            String mappedPan = customSynonyms.get(panClean);
            if (mappedIng != null && (mappedIng.equals(panClean) || panClean.contains(mappedIng))) {
                return true;
            }
            if (mappedPan != null && (mappedPan.equals(ingClean) || ingClean.contains(mappedPan))) {
                return true;
            }
            for (Map.Entry<String, String> e : customSynonyms.entrySet()) {
                boolean ingHits = ingClean.contains(e.getKey()) || ingClean.contains(e.getValue());
                boolean panHits = panClean.contains(e.getKey()) || panClean.contains(e.getValue());
                if (ingHits && panHits) return true;
            }
        }
        for (List<String> group : SYNONYM_GROUPS) {
            boolean ingIn = false;
            boolean panIn = false;
            for (String term : group) {
                if (!ingIn && containsPhrase(ingClean, term)) ingIn = true;
                if (!panIn && containsPhrase(panClean, term)) panIn = true;
                if (ingIn && panIn) return true;
            }
        }
        return false;
    }

    private static boolean compoundsMatch(String ingClean, String panClean) {
        for (Map.Entry<String, List<String>> e : COMPOUND_PARTS.entrySet()) {
            String compound = e.getKey();
            if (ingClean.contains(compound)) {
                for (String part : e.getValue()) {
                    if (containsPhrase(panClean, part)) return true;
                }
            }
            if (panClean.contains(compound)) {
                for (String part : e.getValue()) {
                    if (containsPhrase(ingClean, part)) return true;
                }
            }
        }
        return false;
    }

    private static boolean fuzzyWordMatch(String ingClean, String panClean) {
        String[] ingTokens = ingClean.split("\\s+");
        String[] panTokens = panClean.split("\\s+");
        for (String pt : panTokens) {
            if (pt.length() < 4) continue;
            for (String it : ingTokens) {
                if (it.length() < 4) continue;
                int maxDist = Math.min(it.length(), pt.length()) >= 7 ? 2 : 1;
                if (Math.abs(it.length() - pt.length()) <= maxDist
                        && levenshtein(it, pt) <= maxDist) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[b.length()];
    }

    private static boolean containsPhrase(String text, String phrase) {
        if (text.equals(phrase)) return true;
        int idx = text.indexOf(phrase);
        while (idx >= 0) {
            boolean startOk = idx == 0 || !Character.isLetterOrDigit(text.charAt(idx - 1));
            int end = idx + phrase.length();
            boolean endOk = end == text.length() || !Character.isLetterOrDigit(text.charAt(end));
            if (startOk && endOk) return true;
            idx = text.indexOf(phrase, idx + 1);
        }
        return false;
    }

    private static boolean isKnownUnit(String unit) {
        switch (unit) {
            case "g": case "gm": case "gms": case "gram": case "grams":
            case "kg": case "kgs": case "ml": case "l": case "lt": case "ltr":
            case "cup": case "cups": case "katori": case "tbsp": case "tsp":
            case "tablespoon": case "tablespoons": case "teaspoon": case "teaspoons":
            case "oz": case "lb": case "lbs": case "pinch": case "clove": case "cloves":
            case "pc": case "pcs": case "piece": case "pieces": case "dozen":
            case "bunch": case "sprig": case "sprigs": case "inch": case "bowl":
            case "slice": case "slices": case "pack": case "packet":
                return true;
            default:
                return false;
        }
    }

    private static double parseFractionOrDouble(String token) {
        if (token == null) return 0.0;
        String s = token.trim();
        try {
            if (s.contains(" ")) {
                String[] parts = s.split("\\s+");
                if (parts.length == 2 && parts[1].contains("/")) {
                    String[] frac = parts[1].split("/");
                    double denom = Double.parseDouble(frac[1]);
                    return denom > 0 ? Double.parseDouble(parts[0]) + Double.parseDouble(frac[0]) / denom : 0.0;
                }
            }
            if (s.contains("/")) {
                String[] frac = s.split("/");
                double denom = Double.parseDouble(frac[1]);
                return denom > 0 ? Double.parseDouble(frac[0]) / denom : 0.0;
            }
            return Double.parseDouble(s);
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    private static double parseLeadingDouble(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0.0;
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(raw);
        if (m.find()) {
            String num = m.group(1);
            if (num != null) {
                try {
                    return Double.parseDouble(num);
                } catch (NumberFormatException ignored) {
                    return 0.0;
                }
            }
        }
        return 0.0;
    }

    private static boolean containsDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) return true;
        }
        return false;
    }
}
