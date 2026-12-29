// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ExtractionAccuracyTest {

    @Test
    public void normalizesIndicDigitsAndDozenServings() {
        assertEquals("200g paneer, 3 whistles",
                ExtractionAccuracyUtil.normalizeIndicDigits("२००g paneer, ३ whistles"));
        assertEquals("450", ExtractionAccuracyUtil.normalizeIndicDigits("૪૫૦"));
        assertEquals("12", ExtractionAccuracyUtil.normalizeIndicDigits("௧௨"));
        assertEquals("250", ExtractionAccuracyUtil.normalizeIndicDigits("২৫০"));
        assertEquals(12, ExtractionAccuracyUtil.parseServingCount("1 dozen cookies"));
        assertEquals(6, ExtractionAccuracyUtil.parseServingCount("half dozen muffins"));
        assertEquals(24, ExtractionAccuracyUtil.parseServingCount("2 dozen ladoos"));
    }

    @Test
    public void isoDurationIncludesDaysAndJsonLdUsesTotalTimeFallback() {
        assertEquals(1560, WebRecipeParserUtil.parseIsoDurationMinutes("P1DT2H"));
        String html = "<html><head><script type=\"application/ld+json\">"
                + "{\"@context\":\"https://schema.org\",\"@type\":\"Recipe\","
                + "\"name\":\"Dal Makhani - Swasthi's Recipes\","
                + "\"prepTime\":\"PT15M\",\"totalTime\":\"PT1H15M\","
                + "\"recipeYield\":\"१ dozen servings\","
                + "\"ingredients\":\"200g black lentils\\n2 tbsp butter\","
                + "\"suitableForDiet\":[\"https://schema.org/VegetarianDiet\",\"https://schema.org/GlutenFreeDiet\"],"
                + "\"image\":["
                + "{\"@type\":\"ImageObject\",\"url\":\"https://example.com/small.jpg\",\"width\":300,\"height\":300},"
                + "{\"@type\":\"ImageObject\",\"url\":\"https://example.com/hero.jpg\",\"width\":1200,\"height\":675}"
                + "],"
                + "\"recipeInstructions\":["
                + "{\"@type\":\"HowToSection\",\"name\":\"For the dal\",\"itemListElement\":["
                + "{\"@type\":\"HowToStep\",\"text\":\"Soak lentils overnight.\"},"
                + "{\"@type\":\"HowToStep\",\"text\":\"Pressure cook until soft.\"}"
                + "]},"
                + "{\"@type\":\"HowToSection\",\"name\":\"For the tadka\",\"itemListElement\":["
                + "{\"@type\":\"HowToStep\",\"text\":\"Saute ginger garlic in butter.\"}"
                + "]}"
                + "],"
                + "\"nutrition\":{\"calories\":\"1500 kJ\",\"sodiumContent\":\"0.8 g\",\"proteinContent\":\"12,5 g\",\"servingSize\":\"1 bowl\"}"
                + "}</script></head></html>";

        WebRecipeParserUtil.ParsedWebRecipe parsed = WebRecipeParserUtil.parseHtml(html);
        assertEquals("Dal Makhani", parsed.name);
        assertEquals(15, parsed.prepTimeMinutes);
        assertEquals(60, parsed.cookTimeMinutes);
        assertEquals(12, parsed.servings);
        assertEquals("https://example.com/hero.jpg", parsed.thumbnailUrl);
        assertTrue(parsed.ingredients.contains("200g black lentils"));
        assertTrue(parsed.instructions.contains("For the dal:"));
        assertTrue(parsed.instructions.contains("1. Soak lentils overnight."));
        assertTrue(parsed.instructions.contains("2. Pressure cook until soft."));
        assertTrue(parsed.instructions.contains("For the tadka:"));
        assertTrue(parsed.instructions.contains("3. Saute ginger garlic in butter."));
        assertEquals("359", parsed.calories);
        assertEquals("800", parsed.sodium);
        assertEquals("12.5", parsed.protein);
        assertEquals("", parsed.servingWeightGrams);
        assertEquals("json_ld", parsed.nutritionSource);
        assertTrue(parsed.dietaryTags.contains("Vegetarian"));
        assertTrue(parsed.dietaryTags.contains("GlutenFree"));
    }

    @Test
    public void parseHtmlScoresMultipleNodesAndHandlesEmptyNutrition() {
        String html = "<html><head>"
                + "<script type=\"application/ld+json\">{\"@type\":\"Recipe\",\"name\":\"Teaser Paneer\"}</script>"
                + "<script type=\"application/ld+json\">{\"@type\":\"Recipe\",\"name\":\"Full Paneer Butter Masala\","
                + "\"recipeIngredient\":[\"250g paneer\",\"2 tomatoes\"],"
                + "\"recipeInstructions\":{\"@type\":\"HowToStep\",\"text\":\"Simmer gravy and add paneer.\"},"
                + "\"nutrition\":{\"calories\":\"\",\"proteinContent\":\"\"}}</script>"
                + "</head></html>";
        WebRecipeParserUtil.ParsedWebRecipe parsed = WebRecipeParserUtil.parseHtml(html);
        assertEquals("Full Paneer Butter Masala", parsed.name);
        assertTrue(parsed.ingredients.contains("250g paneer"));
        assertTrue(parsed.instructions.contains("1. Simmer gravy and add paneer."));
        assertEquals("", parsed.nutritionSource);
    }

    @Test
    public void microdataAndWprmFallbackRecoverMissingFields() {
        String html = "<html><head><title>Aloo Gobi | Hebbars Kitchen</title>"
                + "<meta property=\"og:image\" content=\"https://example.com/site-logo.png\">"
                + "<meta name=\"twitter:image\" content=\"https://example.com/aloo-gobi-real.jpg\">"
                + "<meta property=\"article:author\" content=\"Chef Asha\"></head><body>"
                + "<li class=\"wprm-recipe-ingredient\">2 potatoes, cubed</li>"
                + "<li class=\"wprm-recipe-ingredient\">1 cauliflower</li>"
                + "<div class=\"wprm-recipe-instruction-text\">Fry potatoes until golden.</div>"
                + "</body></html>";
        WebRecipeParserUtil.ParsedWebRecipe parsed = WebRecipeParserUtil.parseHtml(html);
        assertEquals("Aloo Gobi", parsed.name);
        assertEquals("Chef Asha", parsed.chef);
        assertEquals("https://example.com/aloo-gobi-real.jpg", parsed.thumbnailUrl);
        assertTrue(parsed.ingredients.contains("2 potatoes, cubed"));
        assertTrue(parsed.instructions.contains("1. Fry potatoes until golden."));
    }

    @Test
    public void bilingualDescriptionPrefersRequestedLanguageAndStripsSponsorLinks() {
        String desc = "Ingredients:\n2 cups rice\n1 tsp salt\n\n"
                + "---\n"
                + "सामग्री:\n२ कप चावल\n१ छोटा चम्मच नमक\nयह एक स्वादिष्ट पारंपरिक भारतीय रेसिपी है।\n\n"
                + "Products I use:\nhttps://amazon.in/dp/air-fryer-promo\nUse code SAVE20";
        WebRecipeParserUtil.ParsedWebRecipe hiResult = new WebRecipeParserUtil.ParsedWebRecipe();
        WebRecipeParserUtil.extractRecipeFromVideoDescription(desc, hiResult, "hi");
        assertTrue(hiResult.ingredients.contains("२ कप चावल"));
        assertFalse(hiResult.cookware.contains("air fryer"));

        WebRecipeParserUtil.ParsedWebRecipe enResult = new WebRecipeParserUtil.ParsedWebRecipe();
        WebRecipeParserUtil.extractRecipeFromVideoDescription(desc, enResult, "en");
        assertTrue(enResult.ingredients.contains("2 cups rice"));
    }

    @Test
    public void dietaryTagsPreventFalseVegetarianLabelOnChicken() throws Exception {
        JSONObject obj = new JSONObject("{\"suitableForDiet\":[\"https://schema.org/VegetarianDiet\"]}");
        assertEquals("", ExtractionAccuracyUtil.collectDietaryTags(obj, "500g chicken breast"));
        assertEquals("Vegetarian", ExtractionAccuracyUtil.collectDietaryTags(obj, "200g paneer, eggless cake"));
    }

    @Test
    public void titleFramingRoundupBoilerplateHashtagsAndWholeWordHinglishWork() {
        assertEquals("Crispy Aloo Tikki",
                ExtractionAccuracyUtil.stripTitleFraming("@chef_name on Instagram: \"Crispy Aloo Tikki\""));
        assertEquals("Poha",
                ExtractionAccuracyUtil.stripTitleFraming("VIRAL: Poha | Easy & Tasty!"));
        assertTrue(ExtractionAccuracyUtil.isRoundupTitle("25 Easy Paneer Recipes"));
        assertFalse(ExtractionAccuracyUtil.isRoundupTitle("Paneer Butter Masala"));
        assertTrue(ExtractionAccuracyUtil.isBoilerplateLine("Music: Chill Beats"));
        assertTrue(ExtractionAccuracyUtil.isNonCookingChapter("Taste test"));
        assertFalse(ExtractionAccuracyUtil.isNonCookingChapter("Temper the spices"));
        assertEquals("200g paneer cubed",
                ExtractionAccuracyUtil.stripInlineHashtags("200g paneer cubed #paneer #recipe"));
        assertTrue(ExtractionAccuracyUtil.isNoiseImageUrl("https://site.com/img/brand-logo.png"));
        assertEquals("https://site.com/large.jpg",
                ExtractionAccuracyUtil.pickBestSrcsetUrl("https://site.com/sm.jpg 320w, https://site.com/large.jpg 1200w"));
        assertFalse(ExtractionAccuracyUtil.isCredibleMacroTotal("120", "1 cup ghee\n200g paneer"));
        assertEquals("Beverages", WebRecipeParserUtil.mapWebCategoryToAppCategory("Sweet Mango Lassi"));
        assertEquals("Snacks", WebRecipeParserUtil.mapWebCategoryToAppCategory("Crispy Dhokla"));
        assertTrue(WebRecipeParserUtil.isNoiseTitle("लॉग इन"));

        // Whole-word Indic marker detection avoids matching "tel" inside "hotel" or "plate"
        assertFalse(ImportTranslationUtil.looksLikeHinglish("Best hotel plate recipe"));
        assertTrue(ImportTranslationUtil.looksLikeHinglish("sahitya ani kruti for poha"));
    }
}
