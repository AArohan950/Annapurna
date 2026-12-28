// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.annotation.SuppressLint;
import android.content.Context;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Interactive dialogs for Annapurna's power import tools, keeping
 * {@link AddRecipeActivity} focused while wiring offline macro estimation,
 * custom ingredient overrides, optional Open Food Facts lookup, batch link
 * queueing, offline queue management, import history search, local import
 * diagnostics, and opt-in assisted WebView extraction.
 */
public final class ImportToolsDialogHelper {

    public interface ImportCallbacks {
        String getIngredientsText();
        String getInstructionsText();
        int getServings();
        String getCurrentUrl();
        void onApplyEstimatedMacros(String kcal, String protein, String carbs, String fats,
                                    String fiber, String sodium, String provenance);
        void onImportUrlRequested(String url);
        void onTranslateAgainRequested();
        void onAssistedHtmlExtracted(String html, String url);
    }

    private ImportToolsDialogHelper() {
    }

    public static void showToolsMenu(Context context, ImportCallbacks callbacks) {
        int queueCount = ImportQueueStore.size(context);
        String queueLabel = queueCount > 0
                ? "Offline import queue (" + queueCount + ")"
                : "Offline import queue";
        String[] options = {
                "Estimate macros offline from ingredients",
                "Lookup packaged food (Open Food Facts)",
                "Translate recipe to app language again",
                "Batch paste multiple links to queue",
                queueLabel,
                "Import history and search",
                "Local import diagnostics (last 5)",
                "Assisted WebView import (opt in)"
        };
        new MaterialAlertDialogBuilder(context)
                .setTitle("Import tools")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showOfflineMacroDialog(context, callbacks);
                            break;
                        case 1:
                            showOpenFoodFactsDialog(context);
                            break;
                        case 2:
                            callbacks.onTranslateAgainRequested();
                            break;
                        case 3:
                            showBatchPasteDialog(context);
                            break;
                        case 4:
                            showQueueDialog(context, callbacks);
                            break;
                        case 5:
                            showHistoryDialog(context);
                            break;
                        case 6:
                            showDiagnosticsDialog(context);
                            break;
                        case 7:
                            showAssistedWebViewDialog(context, callbacks);
                            break;
                        default:
                            break;
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Interactive per-ingredient macro estimate with toggleable rows and confidence summary. */
    public static void showOfflineMacroDialog(Context context, ImportCallbacks callbacks) {
        String ingredients = callbacks.getIngredientsText();
        if (ingredients == null || ingredients.trim().isEmpty()) {
            Toast.makeText(context, "Add ingredients first to estimate macros.", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<String, CustomIngredientStore.CustomMacroEntry> custom =
                CustomIngredientStore.asLookupMap(context);
        OfflineMacroEstimator.MacroEstimate estimate = OfflineMacroEstimator.estimate(
                ingredients, callbacks.getInstructionsText(), callbacks.getServings(), custom);
        List<OfflineMacroEstimator.IngredientRow> rows = estimate.rows;
        if (rows.isEmpty()) {
            Toast.makeText(context, "No countable ingredients found.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[rows.size()];
        boolean[] checked = new boolean[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            OfflineMacroEstimator.IngredientRow row = rows.get(i);
            checked[i] = row.includedInMacros;
            String status = row.negligible ? "zero cal"
                    : (row.matched ? Math.round(row.calories) + " kcal" : "unmatched");
            labels[i] = row.cleanedName + " (" + status + ")";
        }

        new MaterialAlertDialogBuilder(context)
                .setTitle(estimate.confidenceSummary())
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> {
                    checked[which] = isChecked;
                    rows.get(which).includedInMacros = isChecked;
                })
                .setPositiveButton("Apply per serving", (d, w) -> {
                    double cal = 0, pro = 0, carb = 0, fat = 0, fiber = 0, sodium = 0;
                    for (OfflineMacroEstimator.IngredientRow row : rows) {
                        if (row.includedInMacros && row.matched) {
                            cal += row.calories;
                            pro += row.protein;
                            carb += row.carbs;
                            fat += row.fats;
                            fiber += row.fiber;
                            sodium += row.sodiumMg;
                        }
                    }
                    int s = Math.max(1, estimate.servings);
                    callbacks.onApplyEstimatedMacros(
                            VideoSignalExtractor.formatClean(cal / s),
                            VideoSignalExtractor.formatClean(pro / s),
                            VideoSignalExtractor.formatClean(carb / s),
                            VideoSignalExtractor.formatClean(fat / s),
                            VideoSignalExtractor.formatClean(fiber / s),
                            VideoSignalExtractor.formatClean(sodium / s),
                            "offline_estimate"
                    );
                    Toast.makeText(context, "Estimated macros applied (per serving).", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showOpenFoodFactsDialog(Context context) {
        EditText input = new EditText(context);
        input.setHint("e.g. Amul paneer, protein oats");
        new MaterialAlertDialogBuilder(context)
                .setTitle("Lookup packaged food")
                .setMessage("Queries Open Food Facts only when you tap Search. Saves exact label values locally as a custom ingredient.")
                .setView(input)
                .setPositiveButton("Search", (d, w) -> {
                    String query = input.getText() != null ? input.getText().toString().trim() : "";
                    if (query.isEmpty()) return;
                    AnnapurnaApp app = (AnnapurnaApp) context.getApplicationContext();
                    app.getDiskIOExecutor().execute(() -> {
                        List<OpenFoodFactsLookupHelper.ProductMacro> results =
                                OpenFoodFactsLookupHelper.searchProducts(query, null);
                        android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
                        main.post(() -> {
                            if (results.isEmpty()) {
                                Toast.makeText(context, "No matching packaged foods found.", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            String[] items = new String[results.size()];
                            for (int i = 0; i < results.size(); i++) {
                                OpenFoodFactsLookupHelper.ProductMacro p = results.get(i);
                                items[i] = p.productName + " (" + Math.round(p.caloriesPer100g)
                                        + " kcal, " + Math.round(p.proteinPer100g) + "g P / 100g)";
                            }
                            new MaterialAlertDialogBuilder(context)
                                    .setTitle("Save custom ingredient")
                                    .setItems(items, (dlg, idx) -> {
                                        CustomIngredientStore.save(context, results.get(idx).toCustomEntry());
                                        Toast.makeText(context, "Saved for future offline estimates.", Toast.LENGTH_SHORT).show();
                                    })
                                    .setNegativeButton(android.R.string.cancel, null)
                                    .show();
                        });
                    });
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showBatchPasteDialog(Context context) {
        EditText input = new EditText(context);
        input.setHint("Paste a message containing multiple recipe links");
        input.setMinLines(3);
        new MaterialAlertDialogBuilder(context)
                .setTitle("Batch paste links")
                .setView(input)
                .setPositiveButton("Queue links", (d, w) -> {
                    String text = input.getText() != null ? input.getText().toString() : "";
                    List<String> urls = LinkParserUtil.extractAllUrls(text);
                    int added = 0;
                    for (String url : urls) {
                        if (ImportQueueStore.enqueue(context, url)) added++;
                    }
                    Toast.makeText(context, "Queued " + added + " of " + urls.size() + " links.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showQueueDialog(Context context, ImportCallbacks callbacks) {
        List<ImportQueueStore.QueuedItem> items = ImportQueueStore.queuedItems(context);
        if (items.isEmpty()) {
            Toast.makeText(context, "Offline import queue is empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[items.size()];
        for (int i = 0; i < items.size(); i++) {
            ImportQueueStore.QueuedItem item = items.get(i);
            String retryInfo = item.retryCount > 0 ? " (retries: " + item.retryCount + ")" : "";
            labels[i] = item.url + retryInfo;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle("Offline import queue (" + items.size() + ")")
                .setItems(labels, (d, idx) -> {
                    String url = items.get(idx).url;
                    ImportQueueStore.remove(context, url);
                    callbacks.onImportUrlRequested(url);
                })
                .setPositiveButton("Import next", (d, w) -> {
                    String next = ImportQueueStore.poll(context);
                    if (!next.isEmpty()) callbacks.onImportUrlRequested(next);
                })
                .setNeutralButton("Clear queue", (d, w) -> {
                    ImportQueueStore.clear(context);
                    Toast.makeText(context, "Queue cleared.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showHistoryDialog(Context context) {
        EditText queryInput = new EditText(context);
        queryInput.setHint("Filter by title or link (optional)");
        new MaterialAlertDialogBuilder(context)
                .setTitle("Search import history")
                .setView(queryInput)
                .setPositiveButton("Show", (d, w) -> {
                    String q = queryInput.getText() != null ? queryInput.getText().toString() : "";
                    List<ImportHistoryStore.Entry> entries = ImportHistoryStore.search(context, q, "");
                    if (entries.isEmpty()) {
                        Toast.makeText(context, "No matching history entries.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String[] labels = new String[entries.size()];
                    for (int i = 0; i < entries.size(); i++) {
                        ImportHistoryStore.Entry e = entries.get(i);
                        labels[i] = (e.title.isEmpty() ? e.url : e.title) + " [" + e.source + "]";
                    }
                    new MaterialAlertDialogBuilder(context)
                            .setTitle("Import history (" + entries.size() + ")")
                            .setItems(labels, (dlg, idx) -> {
                                String rollback = ImportHistoryStore.createImportMetadataRollbackPayload(entries.get(idx));
                                Toast.makeText(context, rollback, Toast.LENGTH_SHORT).show();
                            })
                            .setNeutralButton("Clear all", (dlg, which) -> {
                                ImportHistoryStore.clear(context);
                                Toast.makeText(context, "Import history cleared.", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton(android.R.string.ok, null)
                            .show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showDiagnosticsDialog(Context context) {
        List<ImportDiagnosticsStore.DiagnosticEntry> entries = ImportDiagnosticsStore.list(context);
        if (entries.isEmpty()) {
            Toast.makeText(context, "No import diagnostics recorded yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault());
        for (ImportDiagnosticsStore.DiagnosticEntry e : entries) {
            sb.append(df.format(new Date(e.timestampMillis)))
                    .append("\nHost: ").append(e.host)
                    .append("\nStatus: ").append(e.statusCode)
                    .append(" | Branch: ").append(e.parserBranch)
                    .append("\nCharset: ").append(e.charset.isEmpty() ? "n/a" : e.charset)
                    .append(" | Time: ").append(e.elapsedMs).append(" ms")
                    .append("\nNote: ").append(e.note)
                    .append("\n\n");
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle("Local import diagnostics")
                .setMessage(sb.toString().trim())
                .setNeutralButton("Clear", (d, w) -> ImportDiagnosticsStore.clear(context))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private static void showAssistedWebViewDialog(Context context, ImportCallbacks callbacks) {
        String url = callbacks.getCurrentUrl();
        if (url == null || !ImportNetworkUtil.isAllowedRemoteUrl(url)) {
            Toast.makeText(context, "Paste a valid HTTP/HTTPS link first.", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        WebView webView = new WebView(context);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String target = request != null && request.getUrl() != null ? request.getUrl().toString() : "";
                return !ImportNetworkUtil.isAllowedRemoteUrl(target);
            }
        });
        webView.loadUrl(url);
        container.addView(webView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 900));

        new MaterialAlertDialogBuilder(context)
                .setTitle("Assisted WebView import")
                .setMessage("Wait for the page to load, then tap Extract to parse visible recipe data.")
                .setView(container)
                .setPositiveButton("Extract", (d, w) ->
                        webView.evaluateJavascript("document.documentElement.outerHTML", value -> {
                            webView.destroy();
                            if (value != null && value.length() > 10) {
                                String html = decodeJsString(value);
                                callbacks.onAssistedHtmlExtracted(html, url);
                            }
                        }))
                .setNegativeButton(android.R.string.cancel, (d, w) -> webView.destroy())
                .show();
    }

    private static String decodeJsString(String raw) {
        try {
            org.json.JSONArray arr = new org.json.JSONArray("[" + raw + "]");
            return arr.optString(0, "");
        } catch (Exception e) {
            return raw;
        }
    }
}
