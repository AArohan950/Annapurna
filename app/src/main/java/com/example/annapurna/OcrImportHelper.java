// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.List;

/**
 * Bridges raw OCR text copied or shared from screenshots (Instagram Reels,
 * YouTube Shorts, cookbooks, or paper supermarket bills) directly into
 * {@link WebRecipeParserUtil.ParsedWebRecipe} or {@link BillTextParserUtil.ParsedBillItem}
 * lists without bundling heavy on-device OCR models in the base APK.
 */
public final class OcrImportHelper {

    private OcrImportHelper() {
    }

    public static WebRecipeParserUtil.ParsedWebRecipe toParsedRecipe(String rawOcrText) {
        OcrTextExtractorUtil.ParsedOcrRecipe ocr = OcrTextExtractorUtil.parseScannedText(rawOcrText);
        WebRecipeParserUtil.ParsedWebRecipe parsed = new WebRecipeParserUtil.ParsedWebRecipe();
        parsed.name = ocr.getTitle();
        parsed.ingredients = ocr.getJoinedIngredients();
        parsed.instructions = ocr.getJoinedInstructions();
        parsed.hasRichDetails = !parsed.ingredients.isEmpty() || !parsed.instructions.isEmpty();

        VideoSignalExtractor.MacroSignals macros =
                VideoSignalExtractor.extractMacrosFromText(rawOcrText, 2, "ocr_screenshot");
        if (macros.hasAnyMacro()) {
            parsed.calories = macros.calories;
            parsed.protein = macros.protein;
            parsed.carbs = macros.carbs;
            parsed.fats = macros.fats;
            parsed.fiber = macros.fiber;
            parsed.sodium = macros.sodium;
            parsed.nutritionSource = "ocr_screenshot";
        }
        return parsed;
    }

    public static List<BillTextParserUtil.ParsedBillItem> toBillItems(String rawOcrBillText) {
        return BillTextParserUtil.parseBillText(rawOcrBillText);
    }
}
