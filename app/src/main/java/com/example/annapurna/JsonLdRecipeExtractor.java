// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

/**
 * Focused helper extracted from {@link WebRecipeParserUtil} for discovering and
 * parsing Schema.org {@code JSON-LD} {@code Recipe} nodes (including nested
 * {@code @graph} arrays, nutrition micronutrients, and {@code suitableForDiet}).
 */
public final class JsonLdRecipeExtractor {

    private JsonLdRecipeExtractor() {
    }

    public static JSONObject findRecipeNode(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) return null;
        String trimmed = rawJson.trim();
        try {
            if (trimmed.startsWith("[")) {
                return findRecipeInArray(new JSONArray(trimmed));
            }
            if (trimmed.startsWith("{")) {
                return findRecipeInObject(new JSONObject(trimmed));
            }
        } catch (JSONException ignored) {
        }
        return null;
    }

    private static JSONObject findRecipeInArray(JSONArray array) {
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.optJSONObject(i);
            if (obj != null) {
                JSONObject found = findRecipeInObject(obj);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JSONObject findRecipeInObject(JSONObject obj) {
        if (isRecipeType(obj.opt("@type"))) {
            return obj;
        }
        JSONArray graph = obj.optJSONArray("@graph");
        if (graph != null) {
            return findRecipeInArray(graph);
        }
        return null;
    }

    public static boolean isRecipeType(Object typeObj) {
        if (typeObj instanceof String) {
            return "Recipe".equalsIgnoreCase(((String) typeObj).trim());
        }
        if (typeObj instanceof JSONArray) {
            JSONArray arr = (JSONArray) typeObj;
            for (int i = 0; i < arr.length(); i++) {
                if ("Recipe".equalsIgnoreCase(arr.optString(i, "").trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Formats a {@code suitableForDiet} Schema.org URI or plain label into readable text. */
    public static String cleanDietTag(String rawDiet) {
        if (rawDiet == null || rawDiet.trim().isEmpty()) return "";
        String trimmed = rawDiet.trim();
        int slash = trimmed.lastIndexOf('/');
        String tail = slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
        return tail.replace("Diet", "").replace("_", " ").trim();
    }

    /** Checks whether a page contains at least one parseable JSON-LD Recipe block. */
    public static boolean hasJsonLdRecipe(String html) {
        if (html == null || html.isEmpty()) return false;
        String lower = html.toLowerCase(Locale.ROOT);
        int from = 0;
        while (from < lower.length()) {
            int start = lower.indexOf("<script", from);
            if (start < 0) break;
            int tagEnd = html.indexOf('>', start + 7);
            if (tagEnd < 0) break;
            int close = lower.indexOf("</script", tagEnd + 1);
            if (close < 0) break;
            String openTag = lower.substring(start, tagEnd + 1);
            from = close + 8;
            if (openTag.contains("application/ld+json")) {
                if (findRecipeNode(html.substring(tagEnd + 1, close)) != null) {
                    return true;
                }
            }
        }
        return false;
    }
}
