// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Smart unit merging, customizable store aisle ordering, and aisle grouped
 * WhatsApp export formatting for the grocery list.
 */
public final class GroceryMergeAndAisleHelper {

    private static final String PREFS = "grocery_aisle_order";
    private static final String KEY_ORDER = "aisle_order_v1";
    private static final Pattern QTY_UNIT_PATTERN = Pattern.compile(
            "^\\s*(\\d+(?:\\s+\\d+/\\d+|/\\d+|\\.\\d+)?)\\s*([A-Za-z]+)?\\s*$");

    public static final List<String> DEFAULT_AISLE_ORDER = Arrays.asList(
            "Produce", "Dairy", "Grains", "Spices", "Frozen", "Other"
    );

    private GroceryMergeAndAisleHelper() {
    }

    /** Merges compatible quantities (e.g. "200g" + "250g" -> "450g", "1 cup" + "1/2 cup" -> "1 1/2 cup"). */
    public static String mergeQuantityLabels(String first, String second) {
        String a = first == null ? "" : first.trim();
        String b = second == null ? "" : second.trim();
        if (a.isEmpty()) return b;
        if (b.isEmpty()) return a;
        Matcher ma = QTY_UNIT_PATTERN.matcher(a);
        Matcher mb = QTY_UNIT_PATTERN.matcher(b);
        if (ma.matches() && mb.matches()) {
            String unitA = ma.group(2) == null ? "" : ma.group(2).toLowerCase(Locale.ROOT);
            String unitB = mb.group(2) == null ? "" : mb.group(2).toLowerCase(Locale.ROOT);
            if (normalizeUnit(unitA).equals(normalizeUnit(unitB))) {
                double sum = parseAmount(ma.group(1)) + parseAmount(mb.group(1));
                String formatted = unitA.equals("g") || unitA.equals("gm") || unitA.equals("ml")
                        ? VideoSignalExtractor.formatClean(sum)
                        : KitchenFeatureHelpers.formatKitchenFraction(sum);
                String outUnit = unitA.isEmpty() ? "" : (unitA.equals("g") || unitA.equals("ml") ? unitA : " " + unitA);
                return formatted + outUnit;
            }
        }
        return a + " + " + b;
    }

    public static void saveAisleOrder(Context context, List<String> order) {
        if (context == null || order == null || order.isEmpty()) return;
        JSONArray arr = new JSONArray();
        for (String aisle : order) arr.put(aisle);
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_ORDER, arr.toString()).apply();
    }

    public static List<String> loadAisleOrder(Context context) {
        if (context == null) return new ArrayList<>(DEFAULT_AISLE_ORDER);
        String raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_ORDER, "");
        if (raw == null || raw.isEmpty()) return new ArrayList<>(DEFAULT_AISLE_ORDER);
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String v = arr.optString(i, "").trim();
                if (!v.isEmpty() && !out.contains(v)) out.add(v);
            }
        } catch (Exception e) {
            AppLog.warn("AisleOrder", "Corrupt aisle order JSON", e);
        }
        for (String def : DEFAULT_AISLE_ORDER) {
            if (!out.contains(def)) out.add(def);
        }
        return out;
    }

    public static String guessAisle(String itemName) {
        String lower = itemName == null ? "" : itemName.toLowerCase(Locale.ROOT);
        if (containsAny(lower, "onion", "tomato", "potato", "spinach", "palak", "coriander", "garlic", "ginger", "chilli", "chili", "lemon", "apple", "banana", "carrot")) return "Produce";
        if (containsAny(lower, "milk", "paneer", "curd", "dahi", "butter", "cheese", "ghee", "cream", "yogurt")) return "Dairy";
        if (containsAny(lower, "rice", "atta", "flour", "dal", "lentil", "oats", "quinoa", "poha", "suji", "besan", "bread")) return "Grains";
        if (containsAny(lower, "turmeric", "haldi", "cumin", "jeera", "masala", "salt", "pepper", "cardamom", "cinnamon", "clove", "mustard", "spice")) return "Spices";
        if (containsAny(lower, "frozen", "ice cream", "peas frozen")) return "Frozen";
        return "Other";
    }

    /** Formats grocery items grouped neatly by aisle for WhatsApp / text sharing. */
    public static String formatGroceryListByAisle(
            List<GroceryItemEntity> items, List<String> aisleOrder, boolean includeCheckboxes) {
        if (items == null || items.isEmpty()) return "";
        List<String> order = (aisleOrder == null || aisleOrder.isEmpty()) ? DEFAULT_AISLE_ORDER : aisleOrder;
        Map<String, List<GroceryItemEntity>> grouped = new LinkedHashMap<>();
        for (String aisle : order) grouped.put(aisle, new ArrayList<>());
        for (GroceryItemEntity item : items) {
            if (item == null || item.getName() == null || item.getName().trim().isEmpty()) continue;
            String aisle = guessAisle(item.getName());
            grouped.computeIfAbsent(aisle, k -> new ArrayList<>()).add(item);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, List<GroceryItemEntity>> entry : grouped.entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(entry.getKey()).append(":\n");
            for (GroceryItemEntity item : entry.getValue()) {
                String prefix = includeCheckboxes ? (item.isPurchased() ? "[x] " : "[ ] ") : "* ";
                sb.append(prefix).append(item.getName().trim()).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private static String normalizeUnit(String unit) {
        if ("gm".equals(unit) || "gram".equals(unit) || "grams".equals(unit)) return "g";
        if ("cups".equals(unit)) return "cup";
        if ("tbsps".equals(unit) || "tablespoon".equals(unit) || "tablespoons".equals(unit)) return "tbsp";
        if ("tsps".equals(unit) || "teaspoon".equals(unit) || "teaspoons".equals(unit)) return "tsp";
        return unit;
    }

    private static double parseAmount(String raw) {
        if (raw == null) return 0.0;
        String s = raw.trim();
        try {
            if (s.contains(" ")) {
                String[] parts = s.split("\\s+");
                return Double.parseDouble(parts[0]) + parseFraction(parts[1]);
            }
            if (s.contains("/")) return parseFraction(s);
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0.0;
        }
    }

    private static double parseFraction(String f) {
        String[] parts = f.split("/");
        if (parts.length != 2) return 0.0;
        double den = Double.parseDouble(parts[1]);
        return den == 0.0 ? 0.0 : Double.parseDouble(parts[0]) / den;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}
