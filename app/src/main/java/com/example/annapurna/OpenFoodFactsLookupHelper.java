// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Optional, user-triggered packaged food lookup against Open Food Facts.
 * Never invoked automatically during recipe import so core imports stay
 * completely private and fast.
 */
public final class OpenFoodFactsLookupHelper {

    private static final String SEARCH_ENDPOINT =
            "https://world.openfoodfacts.org/cgi/search.pl?search_simple=1&action=process&json=1&page_size=5&search_terms=";

    public static final class ProductMacro {
        public final String productName;
        public final String brand;
        public final double caloriesPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatsPer100g;
        public final double fiberPer100g;
        public final double sodiumMgPer100g;

        public ProductMacro(String productName, String brand,
                            double caloriesPer100g, double proteinPer100g,
                            double carbsPer100g, double fatsPer100g,
                            double fiberPer100g, double sodiumMgPer100g) {
            this.productName = productName != null ? productName : "";
            this.brand = brand != null ? brand : "";
            this.caloriesPer100g = Math.max(0.0, caloriesPer100g);
            this.proteinPer100g = Math.max(0.0, proteinPer100g);
            this.carbsPer100g = Math.max(0.0, carbsPer100g);
            this.fatsPer100g = Math.max(0.0, fatsPer100g);
            this.fiberPer100g = Math.max(0.0, fiberPer100g);
            this.sodiumMgPer100g = Math.max(0.0, sodiumMgPer100g);
        }

        public CustomIngredientStore.CustomMacroEntry toCustomEntry() {
            String display = brand.isEmpty() ? productName : brand + " " + productName;
            return new CustomIngredientStore.CustomMacroEntry(
                    display.trim(),
                    caloriesPer100g, proteinPer100g, carbsPer100g,
                    fatsPer100g, fiberPer100g, sodiumMgPer100g);
        }
    }

    private OpenFoodFactsLookupHelper() {
    }

    /** Blocking search. Call off the main thread only on explicit user action. */
    public static List<ProductMacro> searchProducts(String query, AtomicBoolean cancelled) {
        if (query == null || query.trim().isEmpty()) return new ArrayList<>();
        try {
            String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name());
            String url = SEARCH_ENDPOINT + encoded;
            ImportNetworkUtil.RawResponse res = ImportNetworkUtil.fetchBytes(
                    url, 250_000, ImportNetworkUtil.FALLBACK_USER_AGENTS[2],
                    "en-US,en;q=0.9", true, cancelled);
            if (res.status != 200 || res.bytes.length == 0) return new ArrayList<>();
            return parseSearchJson(new String(res.bytes, StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    static List<ProductMacro> parseSearchJson(String json) {
        List<ProductMacro> out = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) return out;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray products = root.optJSONArray("products");
            if (products == null) return out;
            for (int i = 0; i < products.length(); i++) {
                JSONObject p = products.optJSONObject(i);
                if (p == null) continue;
                String name = p.optString("product_name", "").trim();
                if (name.isEmpty()) continue;
                String brand = p.optString("brands", "").trim();
                JSONObject nutr = p.optJSONObject("nutriments");
                if (nutr == null) continue;
                double kcal = nutr.optDouble("energy-kcal_100g", 0.0);
                double pro = nutr.optDouble("proteins_100g", 0.0);
                double carbs = nutr.optDouble("carbohydrates_100g", 0.0);
                double fat = nutr.optDouble("fat_100g", 0.0);
                double fiber = nutr.optDouble("fiber_100g", 0.0);
                // Open Food Facts stores sodium in grams per 100g; convert to mg.
                double sodiumMg = nutr.optDouble("sodium_100g", 0.0) * 1000.0;
                out.add(new ProductMacro(name, brand, kcal, pro, carbs, fat, fiber, sodiumMg));
            }
        } catch (Exception ignored) {
        }
        return out;
    }
}
