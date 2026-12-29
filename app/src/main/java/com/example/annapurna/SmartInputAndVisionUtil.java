// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Offline natural language, OCR layout geometry, voice cooking Q and A,
 * recipe dictation segmentation, page contrast cleanup, and local produce
 * freshness cue analyzer.
 */
public final class SmartInputAndVisionUtil {

    private static final Pattern QTY_UNIT_ITEM = Pattern.compile(
            "^(\\d+(?:\\.\\d+)?|half|a|an|one|two|three|four|five|dozen)\\s*"
                    + "(dozen|kg|g|gm|grams|ml|l|litre|liter|packet|packets|pack|box|bunch|cup|cups|tbsp|tsp)?\\s+(.+)$");

    private SmartInputAndVisionUtil() {
    }

    /** Structured action parsed from casual pantry/grocery natural language input. */
    public static final class ParsedKitchenCommand {
        public static final String ACTION_ADD_PANTRY = "ADD_PANTRY";
        public static final String ACTION_MARK_LOW = "MARK_LOW";
        public static final String ACTION_ADD_GROCERY = "ADD_GROCERY";

        public final String action;
        public final String itemName;
        public final String quantityText;

        public ParsedKitchenCommand(String action, String itemName, String quantityText) {
            this.action = action;
            this.itemName = itemName;
            this.quantityText = quantityText;
        }
    }

    /** Parses phrases like "bought 2 kg onions, half dozen eggs, low on haldi". */
    public static List<ParsedKitchenCommand> parseNaturalCommand(@Nullable String input) {
        if (input == null || input.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String normalized = input
                .replaceAll("(?i)\\band\\s+(?=bought|need|buy|low|out of|running low)", ",")
                .replaceAll("(?i),\\s*and\\s+", ", ");
        String[] clauses = normalized.split("[,;\n]+");
        List<ParsedKitchenCommand> commands = new ArrayList<>();
        String inheritedAction = ParsedKitchenCommand.ACTION_ADD_PANTRY;

        for (String raw : clauses) {
            String clause = raw.trim();
            if (clause.isEmpty()) continue;
            String low = clause.toLowerCase(Locale.ROOT);
            String action = inheritedAction;
            String rest = clause;

            if (low.startsWith("bought ") || low.startsWith("got ") || low.startsWith("added ") || low.startsWith("restocked ")) {
                action = ParsedKitchenCommand.ACTION_ADD_PANTRY;
                rest = clause.replaceFirst("(?i)^(bought|got|added|restocked)\\s+", "");
                inheritedAction = action;
            } else if (low.startsWith("running low on ") || low.startsWith("low on ") || low.startsWith("almost out of ") || low.startsWith("finished ")) {
                action = ParsedKitchenCommand.ACTION_MARK_LOW;
                rest = clause.replaceFirst("(?i)^(running low on|low on|almost out of|finished)\\s+", "");
                inheritedAction = action;
            } else if (low.startsWith("need ") || low.startsWith("buy ") || low.startsWith("add ")) {
                action = ParsedKitchenCommand.ACTION_ADD_GROCERY;
                rest = clause.replaceFirst("(?i)^(need|buy|add)\\s+", "");
                inheritedAction = action;
            }

            String qtyText = "";
            String itemName = rest.trim();
            Matcher m = QTY_UNIT_ITEM.matcher(itemName.toLowerCase(Locale.ROOT));
            if (m.find()) {
                String num = normalizeWordNumber(m.group(1));
                String unit = m.group(2) != null ? m.group(2).trim() : "";
                qtyText = unit.isEmpty() ? num : (num + " " + unit);
                itemName = m.group(3).trim();
            }
            if (!itemName.isEmpty()) {
                commands.add(new ParsedKitchenCommand(action, capitalize(itemName), qtyText));
            }
        }
        return commands;
    }

    private static String normalizeWordNumber(String token) {
        String t = token.toLowerCase(Locale.ROOT);
        if ("half".equals(t)) return "0.5";
        if ("a".equals(t) || "an".equals(t) || "one".equals(t)) return "1";
        if ("two".equals(t)) return "2";
        if ("three".equals(t)) return "3";
        if ("four".equals(t)) return "4";
        if ("five".equals(t)) return "5";
        if ("dozen".equals(t)) return "12";
        return token;
    }

    /** Bounding box OCR line used for geometry based recipe segmentation. */
    public static final class OcrBlock {
        public final String text;
        public final int left;
        public final int top;
        public final int right;
        public final int bottom;

        public OcrBlock(String text, int left, int top, int right, int bottom) {
            this.text = text != null ? text.trim() : "";
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    }

    /** Structured page zones extracted from cookbook or handwritten card geometry. */
    public static final class SegmentedRecipePage {
        public final String title;
        public final String ingredients;
        public final String instructions;
        public final String marginNotes;

        public SegmentedRecipePage(String title, String ingredients,
                                   String instructions, String marginNotes) {
            this.title = title;
            this.ingredients = ingredients;
            this.instructions = instructions;
            this.marginNotes = marginNotes;
        }
    }

    public static SegmentedRecipePage segmentOcrLinesByGeometry(
            @Nullable List<OcrBlock> blocks, int pageWidthPx) {
        if (blocks == null || blocks.isEmpty()) {
            return new SegmentedRecipePage("", "", "", "");
        }
        List<OcrBlock> sorted = new ArrayList<>();
        for (OcrBlock b : blocks) {
            if (b != null && !b.text.isEmpty()) sorted.add(b);
        }
        Collections.sort(sorted, Comparator.comparingInt((OcrBlock b) -> b.top).thenComparingInt(b -> b.left));
        if (sorted.isEmpty()) {
            return new SegmentedRecipePage("", "", "", "");
        }

        int safeWidth = Math.max(100, pageWidthPx);
        String title = "";
        List<String> ingredients = new ArrayList<>();
        List<String> instructions = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        String section = "auto";

        for (int i = 0; i < sorted.size(); i++) {
            OcrBlock b = sorted.get(i);
            String low = b.text.toLowerCase(Locale.ROOT);
            if (i == 0 && title.isEmpty() && b.text.length() <= 70 && !low.startsWith("ingredient")) {
                title = b.text;
                continue;
            }
            if (low.startsWith("ingredient") || low.equals("samagri")) {
                section = "ingredients";
                continue;
            }
            if (low.startsWith("method") || low.startsWith("instruction") || low.startsWith("directions") || low.equals("steps")) {
                section = "instructions";
                continue;
            }
            if (low.startsWith("note") || low.startsWith("tip:")) {
                notes.add(b.text);
                continue;
            }
            boolean rightMarginNarrow = b.left > safeWidth * 0.72f && (b.right - b.left) < safeWidth * 0.30f;
            if (rightMarginNarrow && section.equals("auto")) {
                notes.add(b.text);
                continue;
            }
            if ("ingredients".equals(section)) {
                ingredients.add(b.text);
            } else if ("instructions".equals(section)) {
                instructions.add(b.text);
            } else if (looksLikeIngredientLine(b.text)) {
                ingredients.add(b.text);
            } else {
                instructions.add(b.text);
            }
        }
        return new SegmentedRecipePage(title, joinLines(ingredients), joinLines(instructions), joinLines(notes));
    }

    private static boolean looksLikeIngredientLine(String line) {
        String low = line.toLowerCase(Locale.ROOT);
        if (low.length() <= 48 && Pattern.compile("^\\d|^half\\b|^pinch\\b|\\b(cup|tbsp|tsp|kg|g|ml|katori|clove|salt)\\b").matcher(low).find()) {
            return true;
        }
        return low.startsWith("-") || low.startsWith("*");
    }

    /** Offline hands free Cooking Mode voice command and question handler. */
    public static final class VoiceAnswer {
        public final String action; // NEXT, PREV, REPEAT, TIMER_STATUS, START_TIMER, PAUSE_TIMER, SPEAK
        public final String spokenText;

        public VoiceAnswer(String action, String spokenText) {
            this.action = action;
            this.spokenText = spokenText;
        }
    }

    public static VoiceAnswer answerVoiceQuery(
            @Nullable String rawQuery,
            @Nullable RecipeEntity recipe,
            @Nullable String currentStepText,
            long remainingSeconds) {
        String q = rawQuery != null ? rawQuery.trim().toLowerCase(Locale.ROOT) : "";
        if (q.isEmpty()) {
            return new VoiceAnswer("SPEAK", "Say next step, repeat, timer status, or ask how much of an ingredient.");
        }
        if (q.contains("next") || q.contains("forward")) {
            return new VoiceAnswer("NEXT", "Moving to the next step.");
        }
        if (q.contains("previous") || q.contains("back") || q.contains("last step")) {
            return new VoiceAnswer("PREV", "Going back to the previous step.");
        }
        if (q.contains("repeat") || q.contains("again")) {
            return new VoiceAnswer("REPEAT",
                    currentStepText != null && !currentStepText.isEmpty() ? currentStepText : "No step selected.");
        }
        if (q.contains("pause timer") || q.contains("stop timer")) {
            return new VoiceAnswer("PAUSE_TIMER", "Pausing the timer.");
        }
        if (q.contains("start timer")) {
            return new VoiceAnswer("START_TIMER", "Starting the timer.");
        }
        if (q.contains("time left") || q.contains("how long") || q.contains("timer")) {
            if (remainingSeconds <= 0) {
                return new VoiceAnswer("TIMER_STATUS", "No countdown timer is running right now.");
            }
            long mins = remainingSeconds / 60;
            long secs = remainingSeconds % 60;
            return new VoiceAnswer("TIMER_STATUS",
                    mins > 0 ? mins + " minutes and " + secs + " seconds remaining."
                            : secs + " seconds remaining.");
        }
        if (q.startsWith("how much ") || q.contains("quantity of ")) {
            String target = q.replaceFirst(".*?(how much|quantity of)\\s+", "").replace("?", "").trim();
            if (recipe != null && recipe.getIngredients() != null && !target.isEmpty()) {
                for (String line : recipe.getIngredients().split("\\r?\\n")) {
                    if (line.toLowerCase(Locale.ROOT).contains(target)) {
                        return new VoiceAnswer("SPEAK", line.trim());
                    }
                }
                return new VoiceAnswer("SPEAK", "I did not find " + target + " in the ingredient list.");
            }
        }
        return new VoiceAnswer("SPEAK", "Try asking next step, repeat, time left, or how much salt.");
    }

    /** Structured draft parsed from conversational recipe dictation. */
    public static final class ParsedDictatedRecipe {
        public final String title;
        public final int servings;
        public final int cookMinutes;
        public final String ingredients;
        public final String instructions;

        public ParsedDictatedRecipe(String title, int servings, int cookMinutes,
                                    String ingredients, String instructions) {
            this.title = title;
            this.servings = servings;
            this.cookMinutes = cookMinutes;
            this.ingredients = ingredients;
            this.instructions = instructions;
        }
    }

    public static ParsedDictatedRecipe parseDictatedRecipe(@Nullable String transcript) {
        if (transcript == null || transcript.trim().isEmpty()) {
            return new ParsedDictatedRecipe("", 0, 0, "", "");
        }
        String clean = transcript.trim();
        String low = clean.toLowerCase(Locale.ROOT);

        int servings = 0;
        Matcher sm = Pattern.compile("\\bserves?\\s+(\\d+|two|three|four|five|six)\\b").matcher(low);
        if (sm.find()) {
            try {
                servings = Integer.parseInt(normalizeWordNumber(sm.group(1)));
            } catch (NumberFormatException ignored) {
                servings = 0;
            }
        }

        int cookMinutes = 0;
        Matcher cm = Pattern.compile("\\bcook(?:\\s+for)?\\s+(\\d+)\\s*(?:min|mins|minutes)\\b").matcher(low);
        if (cm.find()) {
            try {
                cookMinutes = Integer.parseInt(cm.group(1));
            } catch (NumberFormatException ignored) {
                cookMinutes = 0;
            }
        }

        int ingIdx = low.indexOf("ingredients are");
        if (ingIdx < 0) ingIdx = low.indexOf("ingredients:");
        int stepIdx = low.indexOf("first step");
        if (stepIdx < 0) stepIdx = low.indexOf("steps:");
        if (stepIdx < 0) stepIdx = low.indexOf("method:");

        String title = "";
        String ingBlock = "";
        String stepBlock = "";

        if (ingIdx > 0) {
            title = capitalize(clean.substring(0, ingIdx).replaceFirst("[,.;:\\s]+$", "").trim());
            int afterIng = ingIdx + (low.startsWith("ingredients are", ingIdx) ? "ingredients are".length() : "ingredients:".length());
            if (stepIdx > afterIng) {
                ingBlock = clean.substring(afterIng, stepIdx).trim();
                stepBlock = clean.substring(stepIdx).replaceFirst("(?i)^(first step|steps:|method:)\\s*", "").trim();
            } else {
                ingBlock = clean.substring(afterIng).trim();
            }
        } else {
            title = clean.length() > 40 ? clean.substring(0, 40).trim() : clean;
            stepBlock = clean;
        }

        String formattedIng = ingBlock.replaceAll("[,;]+\\s*", "\n").trim();
        String formattedSteps = stepBlock.replaceAll("(?i)\\s+(?:then|next|after that)\\s+", "\n").trim();
        return new ParsedDictatedRecipe(title, servings, cookMinutes, formattedIng, formattedSteps);
    }

    /** Enhances photographed recipe page contrast and evens out dim shadows locally. */
    @Nullable
    public static Bitmap enhancePageBitmap(@Nullable Bitmap source) {
        if (source == null || source.isRecycled()) return null;
        int w = source.getWidth();
        int h = source.getHeight();
        if (w <= 0 || h <= 0) return null;

        int[] pixels = new int[w * h];
        source.getPixels(pixels, 0, w, 0, 0, w, h);

        int minLuma = 255;
        int maxLuma = 0;
        int stride = Math.max(1, (w * h) / 4000);
        for (int i = 0; i < pixels.length; i += stride) {
            int p = pixels[i];
            int luma = (Color.red(p) * 30 + Color.green(p) * 59 + Color.blue(p) * 11) / 100;
            if (luma < minLuma) minLuma = luma;
            if (luma > maxLuma) maxLuma = luma;
        }
        int range = Math.max(30, maxLuma - minLuma);
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            int r = stretchChannel(Color.red(p), minLuma, range);
            int g = stretchChannel(Color.green(p), minLuma, range);
            int b = stretchChannel(Color.blue(p), minLuma, range);
            pixels[i] = Color.argb(255, r, g, b);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(pixels, 0, w, 0, 0, w, h);
        return out;
    }

    private static int stretchChannel(int c, int minLuma, int range) {
        int stretched = ((c - minLuma) * 255) / range;
        return Math.max(0, Math.min(255, stretched));
    }

    /** Offline produce freshness hint computed from pixel color ratios. */
    public static final class FreshnessHint {
        public final String status; // "FRESH", "READY_NOW", "USE_SOON", "UNKNOWN"
        public final double brownRatio;
        public final String message;

        public FreshnessHint(String status, double brownRatio, String message) {
            this.status = status;
            this.brownRatio = brownRatio;
            this.message = message;
        }
    }

    public static FreshnessHint estimateProduceFreshness(@Nullable Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return new FreshnessHint("UNKNOWN", 0.0, "No image available to inspect.");
        }
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int sampled = 0;
        int brownCount = 0;
        int greenCount = 0;
        int stepX = Math.max(1, w / 32);
        int stepY = Math.max(1, h / 32);

        for (int y = 0; y < h; y += stepY) {
            for (int x = 0; x < w; x += stepX) {
                int p = bitmap.getPixel(x, y);
                int r = Color.red(p);
                int g = Color.green(p);
                int b = Color.blue(p);
                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                if (max > 240 && min > 235) continue; // Ignore bright table/background
                if (max < 25) continue;               // Ignore deep shadows
                sampled++;
                if (r > 70 && r < 165 && g > 45 && g < 120 && b < 70 && r >= g && g >= b) {
                    brownCount++;
                } else if (g > r + 15 && g > b + 15) {
                    greenCount++;
                }
            }
        }
        if (sampled == 0) {
            return new FreshnessHint("UNKNOWN", 0.0, "Could not isolate produce surface.");
        }
        double brownRatio = brownCount / (double) sampled;
        double greenRatio = greenCount / (double) sampled;
        if (brownRatio >= 0.30) {
            return new FreshnessHint("USE_SOON", brownRatio,
                    "High browning detected. Great to use soon in smoothies, baking, or cooked dishes.");
        }
        if (brownRatio >= 0.14) {
            return new FreshnessHint("READY_NOW", brownRatio,
                    "Looks ripe and ready to enjoy today or tomorrow.");
        }
        if (greenRatio >= 0.25) {
            return new FreshnessHint("FRESH", brownRatio,
                    "Vibrant green tone detected. Likely still firm and fresh.");
        }
        return new FreshnessHint("FRESH", brownRatio, "Minimal surface browning detected.");
    }

    private static String joinLines(List<String> lines) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(lines.get(i));
        }
        return sb.toString();
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
