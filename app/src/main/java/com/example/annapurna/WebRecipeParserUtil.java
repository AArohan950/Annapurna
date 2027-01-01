// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.json.JSONObject;

import java.util.Locale;

/**
 * Parses Schema.org JSON-LD Recipe metadata, YouTube oEmbed/watch metadata,
 * Instagram caption metadata, OpenGraph tags, and HTML titles using linear-time scanning.
 *
 * <p>Delegates focused parsing concerns to package-private helpers:
 * {@link SchemaOrgRecipeExtractor}, {@link HtmlTextSanitizer},
 * {@link SocialCaptionParser}, and {@link VideoDescriptionRecipeExtractor}.
 */
public class WebRecipeParserUtil {

    public static class ParsedWebRecipe {
        public String name = "";
        public String chef = "";
        public String category = "";
        public String ingredients = "";
        public String instructions = "";
        public String notes = "";
        public int prepTimeMinutes = 0;
        public int cookTimeMinutes = 0;
        public int servings = 0;
        public String calories = "";
        public String protein = "";
        public String carbs = "";
        public String fats = "";
        public String fiber = "";
        public String sugar = "";
        public String sodium = "";
        public String saturatedFat = "";
        public String servingWeightGrams = "";
        public String nutritionSource = "";
        public String nutritionSnippet = "";
        public String macroConfidenceSummary = "";
        public boolean calorieSanityPassed = true;
        public String yieldText = "";
        public String difficulty = "";
        public String cookware = "";
        public String dietaryTags = "";
        public String occasionHint = "";
        public String budgetNote = "";
        public String whistleNote = "";
        public String flameNote = "";
        public String detectedTemp = "";
        public String linkedBlogUrl = "";
        public String companionLinks = "";
        public int introSkipSeconds = 0;
        public boolean isVerticalVideo = false;
        public boolean categoryGuessed = false;
        public String thumbnailUrl = "";
        public boolean hasRichDetails = false;
        /** True when the page looked like a login/consent/private/blocked wall. */
        public boolean importBlocked = false;
        /** True when no usable name was fetched; caller should offer manual entry. */
        public boolean needsManualEntry = false;
        /** Original link, preserved so manual entry still saves the source. */
        public String sourceUrl = "";
        // Set only when imported metadata was translated to the app language: the
        // detected source language and the creator's original wording.
        public String sourceLanguage = "";
        public boolean translatedToEnglish = false;
        public String translatedToLanguage = "";
        public boolean translationTruncated = false;
        public boolean quantityMismatchWarning = false;
        public String originalName = "";
        public String originalNotes = "";
        public String originalIngredients = "";
        public String originalInstructions = "";
        /** Ranked YouTube caption tracks extracted from watch HTML for fallback transcript mining. */
        public java.util.List<VideoSignalExtractor.CaptionTrack> captionTracks = new java.util.ArrayList<>();
        /** Structured YouTube chapter markers with timestamps. */
        public java.util.List<VideoSignalExtractor.ChapterMarker> chapterMarkers = new java.util.ArrayList<>();
        /** HTTP status & parser diagnostics recorded during fetch. */
        public int httpStatus = 0;
        public String parserBranch = "";
        public String detectedCharset = "";
        public long retryAfterMs = 0L;
        public long elapsedMs = 0L;
        public boolean isRoundupPage = false;
        public boolean isPer100gNutrition = false;
        public boolean hasPinnedCommentCue = false;
    }

    private static final int MAX_HTML_LENGTH = 2_000_000;

    public static ParsedWebRecipe parseHtml(String html) {
        return parseHtml(html, "", "en");
    }

    public static ParsedWebRecipe parseHtml(String html, String sourceUrl, String preferredLanguage) {
        ParsedWebRecipe result = new ParsedWebRecipe();
        if (sourceUrl != null && !sourceUrl.isEmpty()) result.sourceUrl = sourceUrl;
        if (html == null || html.trim().isEmpty()) {
            return result;
        }
        String boundedHtml = html.length() > MAX_HTML_LENGTH ? html.substring(0, MAX_HTML_LENGTH) : html;
        String lowerHtml = boundedHtml.toLowerCase(Locale.ROOT);
        result.importBlocked = isBlockedOrLoginWallHtml(lowerHtml);

        // Evaluate all JSON-LD Recipe nodes on the page and keep the richest one
        // rather than stopping at an early teaser node.
        ParsedWebRecipe bestJsonLd = null;
        int bestScore = -1;
        int searchFrom = 0;
        while (searchFrom < lowerHtml.length()) {
            int scriptStart = lowerHtml.indexOf("<script", searchFrom);
            if (scriptStart < 0) break;
            int tagEnd = boundedHtml.indexOf('>', scriptStart + 7);
            if (tagEnd < 0) break;

            String openTagLower = lowerHtml.substring(scriptStart, tagEnd + 1);
            int scriptClose = lowerHtml.indexOf("</script", tagEnd + 1);
            if (scriptClose < 0) break;
            int scriptCloseEnd = boundedHtml.indexOf('>', scriptClose + 8);
            searchFrom = scriptCloseEnd >= 0 ? scriptCloseEnd + 1 : scriptClose + 8;

            if (openTagLower.contains("application/ld+json")) {
                String jsonBlock = boundedHtml.substring(tagEnd + 1, scriptClose).trim();
                JSONObject recipeObj = SchemaOrgRecipeExtractor.findRecipeNode(jsonBlock);
                if (recipeObj != null) {
                    ParsedWebRecipe candidate = new ParsedWebRecipe();
                    if (sourceUrl != null) candidate.sourceUrl = sourceUrl;
                    SchemaOrgRecipeExtractor.populateFromJsonLd(recipeObj, candidate);
                    sanitizeNoiseFields(candidate);
                    int score = ExtractionAccuracyUtil.scoreRecipeCompleteness(candidate);
                    if (score > bestScore) {
                        bestScore = score;
                        bestJsonLd = candidate;
                    }
                }
            }
        }
        if (bestJsonLd != null) {
            result = bestJsonLd;
        }

        // Fill missing structured recipe fields from microdata or WPRM/Tasty/Mediavine cards.
        if (result.ingredients.isEmpty() || result.instructions.isEmpty()) {
            ParsedWebRecipe card = ExtractionAccuracyUtil.extractMicrodataOrCardRecipe(boundedHtml);
            if (result.ingredients.isEmpty() && !card.ingredients.isEmpty()) {
                result.ingredients = card.ingredients;
            }
            if (result.instructions.isEmpty() && !card.instructions.isEmpty()) {
                result.instructions = card.instructions;
            }
            result.hasRichDetails = result.hasRichDetails || card.hasRichDetails;
        }

        // Fallback to OpenGraph / <meta> / <title> using linear-time scanning
        if (result.name.isEmpty()) {
            String ogTitle = SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "property", "og:title");
            if (!ogTitle.isEmpty() && !isNoiseTitle(cleanHtmlText(ogTitle))) {
                result.name = cleanImportedTitle(cleanHtmlText(ogTitle));
            }
        }
        if (result.name.isEmpty()) {
            String titleInner = SchemaOrgRecipeExtractor.extractTitleTagText(boundedHtml, lowerHtml);
            if (!titleInner.isEmpty() && !isNoiseTitle(cleanHtmlText(titleInner))) {
                result.name = cleanImportedTitle(cleanHtmlText(titleInner));
            }
        }
        if (result.chef.isEmpty()) {
            String author = SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "name", "author");
            if (author.isEmpty()) author = SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "property", "article:author");
            if (author.isEmpty()) author = SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "name", "twitter:creator");
            if (author.isEmpty()) author = SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "property", "og:site_name");
            String cleanedAuthor = cleanHtmlText(author);
            if (ExtractionAccuracyUtil.isUsableAuthor(cleanedAuthor) && !isNoiseTitle(cleanedAuthor)) {
                result.chef = cleanedAuthor;
            }
        }
        if (result.thumbnailUrl.isEmpty() || ExtractionAccuracyUtil.isNoiseImageUrl(result.thumbnailUrl)) {
            String ogImage = cleanHtmlText(SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "property", "og:image"));
            if (ExtractionAccuracyUtil.isNoiseImageUrl(ogImage)) {
                ogImage = cleanHtmlText(SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "name", "twitter:image"));
            }
            if (ExtractionAccuracyUtil.isNoiseImageUrl(ogImage)) {
                String srcset = SchemaOrgRecipeExtractor.extractTagAttributeContent(boundedHtml, lowerHtml, "<img", "srcset", "");
                if (!srcset.isEmpty()) ogImage = ExtractionAccuracyUtil.pickBestSrcsetUrl(srcset);
            }
            if (!ogImage.isEmpty() && !ExtractionAccuracyUtil.isNoiseImageUrl(ogImage)) {
                result.thumbnailUrl = ogImage;
            }
        }
        if (result.ingredients.isEmpty() || result.instructions.isEmpty() || result.calories.isEmpty()) {
            String description = SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "property", "og:description");
            if (description.isEmpty()) {
                description = SchemaOrgRecipeExtractor.extractMetaContent(boundedHtml, lowerHtml, "name", "description");
            }
            if (!description.isEmpty() && !isNoiseTitle(cleanHtmlText(description))) {
                extractRecipeFromVideoDescription(
                        cleanHtmlTextPreservingNewlines(description), result, preferredLanguage);
            }
        }
        if (ExtractionAccuracyUtil.isRoundupTitle(result.name)) {
            result.isRoundupPage = true;
            result.hasRichDetails = false;
        }
        if (!result.calories.isEmpty()
                && !ExtractionAccuracyUtil.isCredibleMacroTotal(result.calories, result.ingredients)) {
            result.calorieSanityPassed = false;
        }
        sanitizeNoiseFields(result);
        if (!result.name.isEmpty()) result.importBlocked = false;
        result.needsManualEntry = result.name.isEmpty();
        return result;
    }

    public static ParsedWebRecipe parseYouTubeOEmbedJson(String json, String videoId) {
        return SocialCaptionParser.parseYouTubeOEmbedJson(json, videoId);
    }

    public static ParsedWebRecipe parseSocialOEmbedJson(String json) {
        return SocialCaptionParser.parseSocialOEmbedJson(json);
    }

    public static ParsedWebRecipe parseYouTubeHtml(String html, String videoId) {
        return parseYouTubeHtml(html, videoId, "", "en");
    }

    public static ParsedWebRecipe parseYouTubeHtml(
            String html, String videoId, String sourceUrl, String preferredLanguage) {
        return SocialCaptionParser.parseYouTubeHtml(html, videoId, sourceUrl, preferredLanguage);
    }

    static String cleanYouTubeTitle(String title, String channelName) {
        return SocialCaptionParser.cleanYouTubeTitle(title, channelName);
    }

    public static ParsedWebRecipe parseInstagramHtml(String html) {
        return parseInstagramHtml(html, "", "en");
    }

    public static ParsedWebRecipe parseInstagramHtml(
            String html, String sourceUrl, String preferredLanguage) {
        return SocialCaptionParser.parseInstagramHtml(html, sourceUrl, preferredLanguage);
    }

    /** Clears login/consent/private-wall text so it is never saved as recipe data. */
    public static void sanitizeNoiseFields(ParsedWebRecipe result) {
        HtmlTextSanitizer.sanitizeNoiseFields(result);
    }

    /** Titles/headers that are platform walls, not recipe or author names. */
    public static boolean isNoiseTitle(String text) {
        return HtmlTextSanitizer.isNoiseTitle(text);
    }

    /**
     * Strong wall markers only: ordinary YouTube/Instagram pages also contain
     * generic "sign in"/"log in" links, so those alone must not flag a page.
     * Input is expected to be lower-cased HTML (or a short error body).
     */
    public static boolean isBlockedOrLoginWallHtml(String lowerHtml) {
        return HtmlTextSanitizer.isBlockedOrLoginWallHtml(lowerHtml);
    }

    public static void extractRecipeFromVideoDescription(String description, ParsedWebRecipe result) {
        VideoDescriptionRecipeExtractor.extractRecipeFromVideoDescription(description, result);
    }

    public static void extractRecipeFromVideoDescription(
            String description, ParsedWebRecipe result, String preferredLanguage) {
        VideoDescriptionRecipeExtractor.extractRecipeFromVideoDescription(description, result, preferredLanguage);
    }

    static boolean isQuantityFirst(String text) {
        return VideoDescriptionRecipeExtractor.isQuantityFirst(text);
    }

    static int extractServingsHint(String line) {
        return VideoDescriptionRecipeExtractor.extractServingsHint(line);
    }

    static void extractTimeHints(String line, ParsedWebRecipe result) {
        VideoDescriptionRecipeExtractor.extractTimeHints(line, result);
    }

    static String stripListNumberingPublic(String text) {
        return VideoDescriptionRecipeExtractor.stripListNumbering(text);
    }

    public static int parseIsoDurationMinutes(String isoDuration) {
        return SchemaOrgRecipeExtractor.parseIsoDurationMinutes(isoDuration);
    }

    static String cleanImportedTitle(String title) {
        return HtmlTextSanitizer.cleanImportedTitle(title);
    }

    static String cleanHtmlTextPreservingNewlines(String text) {
        return HtmlTextSanitizer.cleanHtmlTextPreservingNewlines(text);
    }

    static String cleanHtmlText(String text) {
        return HtmlTextSanitizer.cleanHtmlText(text);
    }

    public static String mapWebCategoryToAppCategory(String webCategory) {
        if (webCategory == null || webCategory.trim().isEmpty()) return "Main Course";
        String lower = webCategory.toLowerCase(Locale.ROOT);
        if (lower.contains("drink") || lower.contains("beverage") || lower.contains("smoothie")
                || lower.contains("tea") || lower.contains("chai") || lower.contains("coffee")
                || lower.contains("lassi") || lower.contains("juice") || lower.contains("milkshake")
                || lower.contains("thandai") || lower.contains("sharbat")) return "Beverages";
        if (lower.contains("breakfast") || lower.contains("brunch") || lower.contains("poha")
                || lower.contains("upma") || lower.contains("idli") || lower.contains("dosa")
                || lower.contains("paratha")) return "Breakfast";
        if (lower.contains("snack") || lower.contains("appetizer") || lower.contains("starter")
                || lower.contains("samosa") || lower.contains("pakora") || lower.contains("chaat")
                || lower.contains("dhokla") || lower.contains("tikki") || lower.contains("bhaji")) return "Snacks";
        if (lower.contains("dessert") || lower.contains("sweet") || lower.contains("cake")
                || lower.contains("mithai") || lower.contains("kheer") || lower.contains("halwa")
                || lower.contains("ladoo") || lower.contains("laddu") || lower.contains("gulab jamun")
                || lower.contains("barfi") || lower.contains("payasam")) return "Sweets";
        if (lower.contains("side") || lower.contains("salad") || lower.contains("chutney")
                || lower.contains("raita") || lower.contains("achar")) return "Side Dish";
        return "Main Course";
    }
}
