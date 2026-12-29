// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.List;

/**
 * Offline sharing, privacy, and export helpers: local Wi-Fi LAN cookbook HTML
 * page builder, biometric app lock preference state, automatic backup rotation
 * pruning, offscreen Canvas recipe card bitmap generator, Obsidian/Notion
 * Markdown plus YAML frontmatter exporter, and kids/guest read only mode flag.
 */
public final class SharingPrivacyBackupAndExportUtil {

    private static final String PREFS_PRIVACY = "privacy_and_guest_mode";
    private static final String KEY_APP_LOCK = "biometric_app_lock_enabled";
    private static final String KEY_GUEST_READ_ONLY = "guest_read_only_mode";

    private SharingPrivacyBackupAndExportUtil() {
    }

    /** Formats a local Wi-Fi browser URL for the temporary read only cookbook viewer. */
    public static String formatLanAddress(String localIp, int port) {
        String ip = (localIp == null || localIp.trim().isEmpty()) ? "127.0.0.1" : localIp.trim();
        int safePort = Math.max(1024, Math.min(65535, port));
        return "http://" + ip + ":" + safePort + "/";
    }

    /** Builds a clean mobile friendly read only HTML index page for LAN browsing. */
    public static String buildLanIndexHtml(String title, List<RecipeEntity> recipes) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html><html><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
                .append("<title>").append(escapeHtml(nonEmpty(title, "Annapurna"))).append("</title>")
                .append("<style>body{font-family:sans-serif;max-width:720px;margin:0 auto;padding:16px;}")
                .append("article{border:1px solid #ddd;border-radius:10px;padding:12px;margin:12px 0;}")
                .append("</style></head><body><h1>")
                .append(escapeHtml(nonEmpty(title, "Annapurna Local Cookbook")))
                .append("</h1>");
        if (recipes != null) {
            for (RecipeEntity r : recipes) {
                if (r == null) continue;
                sb.append("<article><h2>").append(escapeHtml(nonNull(r.getName()))).append("</h2>")
                        .append("<p>").append(escapeHtml(nonNull(r.getCategory())))
                        .append(" | Servings: ").append(Math.max(1, r.getServings()))
                        .append("</p></article>");
            }
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    public static void setAppLockEnabled(Context context, boolean enabled) {
        if (context == null) return;
        context.getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_APP_LOCK, enabled).apply();
    }

    public static boolean isAppLockEnabled(Context context) {
        if (context == null) return false;
        return context.getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
                .getBoolean(KEY_APP_LOCK, false);
    }

    public static void setReadOnlyGuestMode(Context context, boolean enabled) {
        if (context == null) return;
        context.getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_GUEST_READ_ONLY, enabled).apply();
    }

    public static boolean isReadOnlyGuestMode(Context context) {
        if (context == null) return false;
        return context.getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
                .getBoolean(KEY_GUEST_READ_ONLY, false);
    }

    /** Returns older backup filenames beyond the newest keepCount entries for safe pruning. */
    public static List<String> selectBackupsToPrune(
            List<String> sortedFileNamesNewestFirst, int keepCount) {
        List<String> prune = new ArrayList<>();
        if (sortedFileNamesNewestFirst == null) return prune;
        int keep = Math.max(1, keepCount);
        for (int i = keep; i < sortedFileNamesNewestFirst.size(); i++) {
            String name = sortedFileNamesNewestFirst.get(i);
            if (name != null && !name.trim().isEmpty()) prune.add(name);
        }
        return prune;
    }

    /** Renders a clean watermark free shareable recipe card bitmap using Android Canvas. */
    public static Bitmap renderRecipeCardBitmap(RecipeEntity recipe, int widthPx, int heightPx) {
        int w = Math.max(320, widthPx);
        int h = Math.max(240, heightPx);
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.parseColor("#FFF8F2"));

        Paint accent = new Paint(Paint.ANTI_ALIAS_FLAG);
        accent.setColor(Color.parseColor("#D96B27"));
        canvas.drawRect(0, 0, w, 18, accent);

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.parseColor("#1C1B1F"));
        titlePaint.setTextSize(34f);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#49454F"));
        bodyPaint.setTextSize(20f);

        String title = recipe != null ? nonEmpty(recipe.getName(), "Recipe") : "Recipe";
        String meta = recipe != null
                ? nonEmpty(recipe.getCategory(), "Home") + " | Servings: " + Math.max(1, recipe.getServings())
                : "";
        canvas.drawText(title, 32f, 78f, titlePaint);
        canvas.drawText(meta, 32f, 118f, bodyPaint);

        if (recipe != null && recipe.getCalories() != null && !recipe.getCalories().trim().isEmpty()) {
            canvas.drawText("Calories: " + recipe.getCalories().trim() + " kcal", 32f, 152f, bodyPaint);
        }
        return bitmap;
    }

    /** Exports a recipe as portable Markdown with YAML frontmatter for Obsidian, Git, or Notion. */
    public static String toMarkdownWithFrontmatter(RecipeEntity recipe) {
        if (recipe == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("---\n")
                .append("title: \"").append(escapeYaml(nonEmpty(recipe.getName(), "Recipe"))).append("\"\n")
                .append("chef: \"").append(escapeYaml(nonNull(recipe.getChef()))).append("\"\n")
                .append("category: \"").append(escapeYaml(nonNull(recipe.getCategory()))).append("\"\n")
                .append("servings: ").append(Math.max(1, recipe.getServings())).append('\n')
                .append("prep_minutes: ").append(Math.max(0, recipe.getPrepTimeMinutes())).append('\n')
                .append("cook_minutes: ").append(Math.max(0, recipe.getCookTimeMinutes())).append('\n')
                .append("---\n\n")
                .append("# ").append(nonEmpty(recipe.getName(), "Recipe")).append("\n\n")
                .append("## Ingredients\n\n");
        for (String line : nonNull(recipe.getIngredients()).split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) sb.append("* ").append(trimmed).append('\n');
        }
        sb.append("\n## Instructions\n\n");
        int step = 1;
        for (String line : nonNull(recipe.getInstructions()).split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) sb.append(step++).append(". ").append(trimmed).append('\n');
        }
        return sb.toString().trim() + "\n";
    }

    private static String nonNull(String s) { return s == null ? "" : s; }
    private static String nonEmpty(String s, String fb) {
        return (s == null || s.trim().isEmpty()) ? fb : s.trim();
    }
    private static String escapeHtml(String raw) {
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
    private static String escapeYaml(String raw) {
        return raw.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
