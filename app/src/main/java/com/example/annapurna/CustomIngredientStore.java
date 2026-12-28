// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Local store for user-defined per-100g ingredient nutrition overrides.
 * Used by {@link OfflineMacroEstimator} so preferred brands or staples
 * always win over generic lookup values on future video imports.
 */
public final class CustomIngredientStore {

    private static final String PREFS_NAME = "custom_ingredient_macros";
    private static final String KEY_ITEMS = "items";
    static final int MAX_ITEMS = 200;

    public static final class CustomMacroEntry {
        public final String name;
        public final double caloriesPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatsPer100g;
        public final double fiberPer100g;
        public final double sodiumMgPer100g;

        public CustomMacroEntry(String name, double caloriesPer100g, double proteinPer100g,
                                double carbsPer100g, double fatsPer100g,
                                double fiberPer100g, double sodiumMgPer100g) {
            this.name = name != null ? name.trim() : "";
            this.caloriesPer100g = Math.max(0.0, caloriesPer100g);
            this.proteinPer100g = Math.max(0.0, proteinPer100g);
            this.carbsPer100g = Math.max(0.0, carbsPer100g);
            this.fatsPer100g = Math.max(0.0, fatsPer100g);
            this.fiberPer100g = Math.max(0.0, fiberPer100g);
            this.sodiumMgPer100g = Math.max(0.0, sodiumMgPer100g);
        }
    }

    private CustomIngredientStore() {
    }

    public static synchronized void save(Context context, CustomMacroEntry entry) {
        if (context == null || entry == null || entry.name.isEmpty()) return;
        Map<String, CustomMacroEntry> map = loadMap(context);
        String key = normalizeKey(entry.name);
        map.remove(key);
        map.put(key, entry);
        while (map.size() > MAX_ITEMS) {
            String firstKey = map.keySet().iterator().next();
            map.remove(firstKey);
        }
        persist(context, map);
    }

    public static synchronized void remove(Context context, String name) {
        if (context == null || name == null) return;
        Map<String, CustomMacroEntry> map = loadMap(context);
        map.remove(normalizeKey(name));
        persist(context, map);
    }

    public static synchronized List<CustomMacroEntry> list(Context context) {
        if (context == null) return new ArrayList<>();
        return new ArrayList<>(loadMap(context).values());
    }

    public static synchronized Map<String, CustomMacroEntry> asLookupMap(Context context) {
        if (context == null) return Collections.emptyMap();
        return loadMap(context);
    }

    public static String normalizeKey(String name) {
        if (name == null) return "";
        return name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    static Map<String, CustomMacroEntry> loadMap(Context context) {
        Map<String, CustomMacroEntry> map = new LinkedHashMap<>();
        String raw = prefs(context).getString(KEY_ITEMS, "[]");
        try {
            JSONArray array = new JSONArray(raw == null ? "[]" : raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                String name = obj.optString("name", "").trim();
                if (name.isEmpty()) continue;
                map.put(normalizeKey(name), new CustomMacroEntry(
                        name,
                        obj.optDouble("cal", 0.0),
                        obj.optDouble("pro", 0.0),
                        obj.optDouble("carb", 0.0),
                        obj.optDouble("fat", 0.0),
                        obj.optDouble("fiber", 0.0),
                        obj.optDouble("sodium", 0.0)
                ));
            }
        } catch (JSONException ignored) {
        }
        return map;
    }

    private static void persist(Context context, Map<String, CustomMacroEntry> map) {
        JSONArray array = new JSONArray();
        for (CustomMacroEntry e : map.values()) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("name", e.name);
                obj.put("cal", e.caloriesPer100g);
                obj.put("pro", e.proteinPer100g);
                obj.put("carb", e.carbsPer100g);
                obj.put("fat", e.fatsPer100g);
                obj.put("fiber", e.fiberPer100g);
                obj.put("sodium", e.sodiumMgPer100g);
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        prefs(context).edit().putString(KEY_ITEMS, array.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
