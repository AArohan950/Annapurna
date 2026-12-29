// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.Locale;

/**
 * Pure section classification and line filtering helpers extracted from
 * {@link WebRecipeParserUtil} for video descriptions and caption blocks.
 */
final class RecipeDescriptionExtractor {

    private static final String[] INLINE_HEADER_PHRASES = {
            "aavashyak samagri", "banane ki vidhi", "banane ka tarika",
            "kaise banayein", "ingredients", "ingredient list", "instructions",
            "method", "steps", "samagri", "timestamps", "chapters",
            "आवश्यक सामग्री", "बनाने की विधि", "सामग्री", "विधि"
    };

    private RecipeDescriptionExtractor() {
    }

    static boolean isStopSectionHeader(String normalizedKey) {
        if (normalizedKey == null || normalizedKey.isEmpty()) return false;
        return normalizedKey.startsWith("disclaimer") || normalizedKey.startsWith("business inquir")
                || normalizedKey.startsWith("music") || normalizedKey.startsWith("camera")
                || normalizedKey.startsWith("gear") || normalizedKey.startsWith("credits")
                || normalizedKey.startsWith("copyright") || normalizedKey.startsWith("contact")
                || normalizedKey.startsWith("social media");
    }

    static boolean isSocialPromoLine(String line) {
        if (line == null || line.isEmpty()) return false;
        String lower = line.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("www.") || lower.startsWith("#")
                || lower.contains("subscribe") || lower.contains("follow us")
                || lower.contains("follow me") || lower.contains("link in bio")
                || lower.startsWith("like and share") || lower.startsWith("like, share")
                || lower.contains("turn on notifications") || lower.contains("hit the bell");
    }

    static boolean isMetadataOnlyLine(String line, int words, boolean hasDigit) {
        if (line == null || words > 7 || !hasDigit) return false;
        String lower = line.toLowerCase(Locale.ROOT);
        return lower.startsWith("serves") || lower.startsWith("servings")
                || lower.startsWith("prep time") || lower.startsWith("cook time")
                || lower.startsWith("cooking time") || lower.startsWith("total time")
                || lower.startsWith("prep:") || lower.startsWith("cook:");
    }

    static boolean isAllCapsTitle(String text, int words) {
        if (text == null || text.isEmpty()) return false;
        boolean hasUpperCase = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isUpperCase(c)) {
                hasUpperCase = true;
            } else if (Character.isLowerCase(c)) {
                return false;
            }
        }
        return hasUpperCase && words <= 6;
    }

    static boolean isBulletLine(String line) {
        if (line == null) return false;
        String trimmed = line.trim();
        return trimmed.startsWith("-") || trimmed.startsWith("*")
                || trimmed.startsWith("•") || trimmed.startsWith("▪")
                || trimmed.startsWith("✓") || trimmed.startsWith("✔");
    }

    /**
     * Splits a section header that appears mid line, as in single line
     * captions: "... Ingredients: flour, salt Method: mix well".
     */
    static String splitInlineSectionHeaders(
            String text,
            java.util.function.ToIntFunction<String> modeResolver) {
        String result = text;
        for (String phrase : INLINE_HEADER_PHRASES) {
            int searchFrom = 0;
            while (true) {
                String lower = result.toLowerCase(Locale.ROOT);
                int idx = lower.indexOf(phrase, searchFrom);
                if (idx < 0) break;
                searchFrom = idx + phrase.length();
                if (idx == 0 || result.charAt(idx - 1) != ' ') continue;
                int after = idx + phrase.length();
                if (after >= result.length()
                        || (result.charAt(after) != ':' && result.charAt(after) != '-')) {
                    continue;
                }
                String before = lower.substring(Math.max(0, idx - 12), idx).trim();
                if (before.endsWith("wet") || before.endsWith("dry")
                        || before.endsWith("for the") || before.endsWith("for")) {
                    continue;
                }
                int lineStart = lower.lastIndexOf('\n', idx - 1) + 1;
                String linePrefix = lower.substring(lineStart, idx).trim();
                if (!linePrefix.isEmpty() && modeResolver.applyAsInt(linePrefix + " " + phrase) >= 0) {
                    continue;
                }
                result = result.substring(0, idx) + "\n" + result.substring(idx);
                searchFrom = idx + 1 + phrase.length();
            }
        }
        return result;
    }
}
