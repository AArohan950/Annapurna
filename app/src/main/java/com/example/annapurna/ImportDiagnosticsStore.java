// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Telemetry-free local ring buffer recording the last 5 link import attempts.
 * No data ever leaves the device; intended purely for troubleshooting broken sites.
 */
public final class ImportDiagnosticsStore {

    static final int MAX_ENTRIES = 5;
    private static final String PREFS_NAME = "import_diagnostics";
    private static final String KEY_ENTRIES = "entries";

    public static final class DiagnosticEntry {
        public final long timestampMillis;
        public final String host;
        public final int statusCode;
        public final String parserBranch;
        public final String charset;
        public final long elapsedMs;
        public final String note;

        public DiagnosticEntry(long timestampMillis, String host, int statusCode,
                               String parserBranch, String charset, long elapsedMs, String note) {
            this.timestampMillis = timestampMillis;
            this.host = host != null ? host : "";
            this.statusCode = statusCode;
            this.parserBranch = parserBranch != null ? parserBranch : "";
            this.charset = charset != null ? charset : "";
            this.elapsedMs = Math.max(0L, elapsedMs);
            this.note = note != null ? note : "";
        }
    }

    private ImportDiagnosticsStore() {
    }

    public static String hostForUrl(String url) {
        if (url == null || url.trim().isEmpty()) return "";
        try {
            URI uri = URI.create(url.trim());
            return uri.getHost() != null ? uri.getHost() : "";
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    public static synchronized void record(Context context, DiagnosticEntry entry) {
        if (context == null || entry == null) return;
        List<DiagnosticEntry> items = list(context);
        items.add(0, entry);
        while (items.size() > MAX_ENTRIES) {
            items.remove(items.size() - 1);
        }
        prefs(context).edit().putString(KEY_ENTRIES, encode(items)).apply();
    }

    public static synchronized List<DiagnosticEntry> list(Context context) {
        if (context == null) return new ArrayList<>();
        return decode(prefs(context).getString(KEY_ENTRIES, "[]"));
    }

    public static synchronized void clear(Context context) {
        if (context == null) return;
        prefs(context).edit().remove(KEY_ENTRIES).apply();
    }

    static String encode(List<DiagnosticEntry> entries) {
        JSONArray array = new JSONArray();
        for (DiagnosticEntry e : entries) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("ts", e.timestampMillis);
                obj.put("host", e.host);
                obj.put("status", e.statusCode);
                obj.put("branch", e.parserBranch);
                obj.put("charset", e.charset);
                obj.put("elapsedMs", e.elapsedMs);
                obj.put("note", e.note);
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        return array.toString();
    }

    static List<DiagnosticEntry> decode(String raw) {
        List<DiagnosticEntry> out = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return out;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length() && out.size() < MAX_ENTRIES; i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                out.add(new DiagnosticEntry(
                        obj.optLong("ts", 0L),
                        obj.optString("host", ""),
                        obj.optInt("status", 0),
                        obj.optString("branch", ""),
                        obj.optString("charset", ""),
                        obj.optLong("elapsedMs", 0L),
                        obj.optString("note", "")
                ));
            }
        } catch (JSONException ignored) {
            return new ArrayList<>();
        }
        return out;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
