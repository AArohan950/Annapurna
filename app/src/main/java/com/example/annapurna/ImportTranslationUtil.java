// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure plumbing that translates imported recipe metadata (name, ingredients,
 * instructions, notes) to the app language through a pluggable {@link Translator}.
 *
 * <p>Protects numeric quantities, fractions, and kitchen units from being mangled
 * by on-device translation, detects mixed-script Hinglish/Tanglish when language
 * identification reports English/undetermined, prioritizes name/ingredients/steps
 * before spending budget on notes, and flags budget truncation or quantity drift.
 */
public final class ImportTranslationUtil {

    /** Blocking translator; implementations are only called off the main thread. */
    public interface Translator {
        /** Returns a BCP-47 language tag for {@code sample}, or "und" if unknown. */
        String identifyLanguage(String sample) throws Exception;

        /** Translates one line from {@code sourceLanguage} to {@code targetLanguage}. */
        String translate(String text, String sourceLanguage, String targetLanguage) throws Exception;
    }

    static final long DEFAULT_TIMEOUT_MS = 40_000L;
    static final int MAX_SAMPLE_CHARS = 600;
    static final int MAX_TRANSLATED_CHARS = 20_000;

    private static final Pattern QUANTITY_TOKEN_PATTERN = Pattern.compile(
            "\\b\\d+(?:\\s+\\d+/\\d+|/\\d+|\\.\\d+|\\s*(?:[-–]|to)\\s*\\d+(?:\\.\\d+)?)?"
                    + "(?:\\s*(?:cups?|tbsp|tbsps|tablespoons?|tsp|tsps|teaspoons?|gm?|grams?|kg|ml|l|oz|lbs?|katori|chammach|pinch|cloves?|inch|kcal|cal|mg))?\\b"
                    + "|[¼½¾⅐⅑⅒⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞]+",
            Pattern.CASE_INSENSITIVE);

    private static final Set<String> HINGLISH_MARKERS = new HashSet<>(Arrays.asList(
            "samagri", "vidhi", "namak", "haldi", "jeera", "dhaniya", "mirch", "pyaz",
            "tamatar", "adrak", "lahsun", "chammach", "katori", "dahi", "besan", "atta",
            "ghee", "tadka", "pakaye", "bhune", "milaye", "daalein", "banaye", "ubale",
            "kruti", "sahitya", "meeth", "kanda", "lasun", "tel", "vatun", "ghala",
            "rit", "mith", "tel", "vadhar", "nakho",
            "seyimurai", "thevaiyana", "uppu", "manjal", "milagai", "vengayam", "thakkali",
            "upokoron", "pronali", "lobon", "holud", "jire", "peyaj", "roshun", "ada"
    ));

    private ImportTranslationUtil() {
    }

    public static void translateIfNeeded(
            WebRecipeParserUtil.ParsedWebRecipe parsed,
            boolean enabled,
            Translator translator,
            String originalHeaderTemplate
    ) {
        translateIfNeeded(parsed, enabled, translator, originalHeaderTemplate, "en", DEFAULT_TIMEOUT_MS);
    }

    public static void translateIfNeeded(
            WebRecipeParserUtil.ParsedWebRecipe parsed,
            boolean enabled,
            Translator translator,
            String originalHeaderTemplate,
            String targetLanguage
    ) {
        translateIfNeeded(parsed, enabled, translator, originalHeaderTemplate,
                targetLanguage, DEFAULT_TIMEOUT_MS);
    }

    static void translateIfNeeded(
            WebRecipeParserUtil.ParsedWebRecipe parsed,
            boolean enabled,
            Translator translator,
            String originalHeaderTemplate,
            long timeoutMs
    ) {
        translateIfNeeded(parsed, enabled, translator, originalHeaderTemplate, "en", timeoutMs);
    }

    static void translateIfNeeded(
            WebRecipeParserUtil.ParsedWebRecipe parsed,
            boolean enabled,
            Translator translator,
            String originalHeaderTemplate,
            String targetLanguage,
            long timeoutMs
    ) {
        String target = targetLanguage == null ? "en"
                : targetLanguage.trim().toLowerCase(Locale.ROOT);
        if (target.isEmpty()) target = "en";
        if (!enabled || parsed == null || translator == null) return;
        String sample = buildSample(parsed);
        if (sample.isEmpty()) return;

        long deadlineNanos = System.nanoTime() + timeoutMs * 1_000_000L;
        String language;
        try {
            language = translator.identifyLanguage(sample);
        } catch (Exception e) {
            return; // Offline / model unavailable: import the original.
        }
        language = language == null ? "" : language.trim().toLowerCase(Locale.ROOT);
        // Mixed-script Hinglish fallback when ML Kit reports "en" or "und".
        if ((language.isEmpty() || "und".equals(language) || "en".equals(language))
                && !"hi".equals(target) && looksLikeHinglish(sample)) {
            language = "hi";
        }
        if (language.isEmpty() || "und".equals(language)
                || language.equals(target) || language.startsWith(target + "-")) {
            return;
        }

        Budget budget = new Budget(deadlineNanos);
        String originalName = nullToEmpty(parsed.name);
        String originalIngredients = nullToEmpty(parsed.ingredients);
        String originalInstructions = nullToEmpty(parsed.instructions);
        String originalNotes = nullToEmpty(parsed.notes);

        // Priority order: name, ingredients, instructions completely before long notes.
        boolean[] qtyWarning = {false};
        String name = translateField(originalName, language, target, translator, budget, qtyWarning);
        String ingredients = translateField(originalIngredients, language, target, translator, budget, qtyWarning);
        String instructions = translateField(originalInstructions, language, target, translator, budget, qtyWarning);
        String notes = translateField(originalNotes, language, target, translator, budget, qtyWarning);

        boolean nameChanged = !name.equals(originalName);
        boolean ingredientsChanged = !ingredients.equals(originalIngredients);
        boolean instructionsChanged = !instructions.equals(originalInstructions);
        boolean notesChanged = !notes.equals(originalNotes);
        if (!nameChanged && !ingredientsChanged && !instructionsChanged && !notesChanged) {
            return;
        }

        parsed.name = name;
        parsed.ingredients = ingredients;
        parsed.instructions = instructions;
        parsed.sourceLanguage = language;
        parsed.translatedToLanguage = target;
        parsed.translatedToEnglish = "en".equals(target);
        parsed.translationTruncated = budget.truncated;
        parsed.quantityMismatchWarning = qtyWarning[0];
        if (nameChanged) parsed.originalName = originalName;
        if (ingredientsChanged) parsed.originalIngredients = originalIngredients;
        if (instructionsChanged) parsed.originalInstructions = originalInstructions;
        if (notesChanged) parsed.originalNotes = originalNotes;

        // Keep translated notes clean; only append original reference block if notes already
        // carry user-facing header expectation, leaving structured original* fields populated.
        StringBuilder originalBlock = new StringBuilder(formatHeader(originalHeaderTemplate, language));
        appendOriginal(originalBlock, nameChanged ? originalName : "");
        appendOriginal(originalBlock, ingredientsChanged ? originalIngredients : "");
        appendOriginal(originalBlock, instructionsChanged ? originalInstructions : "");
        appendOriginal(originalBlock, notesChanged ? originalNotes : "");
        parsed.notes = notes.isEmpty() ? originalBlock.toString() : notes + "\n\n" + originalBlock;
    }

    static boolean looksLikeHinglish(String sample) {
        if (sample == null || sample.isEmpty()) return false;
        String lower = sample.toLowerCase(Locale.ROOT);
        int hits = 0;
        String[] words = lower.split("[^a-z]+");
        Set<String> seen = new HashSet<>();
        for (String word : words) {
            if (word.isEmpty() || !seen.add(word)) continue;
            if (HINGLISH_MARKERS.contains(word)) {
                hits++;
                if (hits >= 2) return true;
            }
        }
        return false;
    }

    static String buildSample(WebRecipeParserUtil.ParsedWebRecipe parsed) {
        StringBuilder sample = new StringBuilder();
        appendSample(sample, parsed.name);
        appendSample(sample, parsed.ingredients);
        appendSample(sample, parsed.instructions);
        appendSample(sample, parsed.notes);
        String text = sample.toString().trim();
        return text.length() > MAX_SAMPLE_CHARS ? text.substring(0, MAX_SAMPLE_CHARS) : text;
    }

    private static void appendSample(StringBuilder sample, String field) {
        if (field == null || field.trim().isEmpty() || sample.length() >= MAX_SAMPLE_CHARS) return;
        if (sample.length() > 0) sample.append('\n');
        sample.append(field.trim());
    }

    private static String translateField(
            String field, String language, String target,
            Translator translator, Budget budget, boolean[] qtyWarning) {
        if (field.isEmpty()) return field;
        String[] lines = field.split("\n", -1);
        StringBuilder out = new StringBuilder(field.length());
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) out.append('\n');
            out.append(translateLine(lines[i], language, target, translator, budget, qtyWarning));
        }
        return out.toString();
    }

    private static String translateLine(
            String line, String language, String target,
            Translator translator, Budget budget, boolean[] qtyWarning) {
        String trimmed = line.trim();
        if (trimmed.isEmpty() || !hasLetter(trimmed) || isUrlOnly(trimmed)) return line;
        if (!budget.tryConsume(trimmed.length())) return line;
        try {
            // Mask numeric quantities/fractions/units before translation so ML Kit keeps them intact.
            List<String> tokens = new ArrayList<>();
            Matcher m = QUANTITY_TOKEN_PATTERN.matcher(trimmed);
            StringBuffer masked = new StringBuffer();
            while (m.find()) {
                String placeholder = "XQ" + tokens.size() + "Z";
                tokens.add(m.group(0));
                m.appendReplacement(masked, Matcher.quoteReplacement(placeholder));
            }
            m.appendTail(masked);

            String translated = translator.translate(masked.toString(), language, target);
            if (translated == null || translated.trim().isEmpty()) return line;
            String restored = translated.trim();
            for (int i = 0; i < tokens.size(); i++) {
                String placeholder = "XQ" + i + "Z";
                if (restored.contains(placeholder)) {
                    restored = restored.replace(placeholder, tokens.get(i));
                } else {
                    qtyWarning[0] = true;
                }
            }
            if (countDigits(restored) < countDigits(trimmed)) {
                qtyWarning[0] = true;
                return line; // Keep original line if quantities got dropped.
            }
            int indent = 0;
            while (indent < line.length() && Character.isWhitespace(line.charAt(indent))) indent++;
            return line.substring(0, indent) + restored;
        } catch (Exception e) {
            return line;
        }
    }

    private static int countDigits(String s) {
        int count = 0;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) count++;
        }
        return count;
    }

    private static boolean hasLetter(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isLetter(text.charAt(i))) return true;
        }
        return false;
    }

    private static boolean isUrlOnly(String trimmed) {
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www."))
                && !trimmed.contains(" ");
    }

    private static void appendOriginal(StringBuilder block, String original) {
        if (original == null || original.isEmpty()) return;
        block.append('\n').append(original);
    }

    private static String formatHeader(String template, String language) {
        if (template == null || template.trim().isEmpty()) {
            return "Original text (" + language + "):";
        }
        try {
            return String.format(Locale.ROOT, template, language);
        } catch (Exception e) {
            return template;
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /** Overall time/character budget so a slow model can never hang an import. */
    private static final class Budget {
        private final long deadlineNanos;
        private int remainingChars = MAX_TRANSLATED_CHARS;
        boolean truncated = false;

        Budget(long deadlineNanos) {
            this.deadlineNanos = deadlineNanos;
        }

        boolean tryConsume(int chars) {
            if (chars > remainingChars || System.nanoTime() > deadlineNanos) {
                truncated = true;
                return false;
            }
            remainingChars -= chars;
            return true;
        }
    }
}
