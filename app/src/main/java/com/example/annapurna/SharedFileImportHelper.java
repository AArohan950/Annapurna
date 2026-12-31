// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads shared offline recipe files ({@code .html}, {@code .txt}, {@code .url})
 * delivered via {@code EXTRA_STREAM} with a strict size bound and routes them
 * to either the HTML parser, URL extractor, or OCR/text recipe parser.
 */
public final class SharedFileImportHelper {

    public static final int MAX_SHARED_FILE_BYTES = 512 * 1024;
    private static final Pattern URL_SHORTCUT_PATTERN = Pattern.compile("(?m)^URL\\s*=\\s*(https?://\\S+)\\s*$");

    public static final class SharedFileResult {
        public final String extractedUrl;
        public final WebRecipeParserUtil.ParsedWebRecipe parsedRecipe;

        public SharedFileResult(String extractedUrl, WebRecipeParserUtil.ParsedWebRecipe parsedRecipe) {
            this.extractedUrl = extractedUrl != null ? extractedUrl : "";
            this.parsedRecipe = parsedRecipe;
        }
    }

    private SharedFileImportHelper() {
    }

    public static SharedFileResult parseSharedFile(Context context, Uri streamUri, String mimeType) {
        if (context == null || streamUri == null) return new SharedFileResult("", null);
        String scheme = streamUri.getScheme();
        if ("file".equalsIgnoreCase(scheme)) {
            String path = streamUri.getPath();
            String dataDir = context.getApplicationContext().getApplicationInfo().dataDir;
            if (path == null || path.contains("..") || (dataDir != null && path.startsWith(dataDir))) {
                return new SharedFileResult("", null);
            }
        }
        try (InputStream in = context.getContentResolver().openInputStream(streamUri)) {
            if (in == null) return new SharedFileResult("", null);
            String text = readBoundedUtf8(in, MAX_SHARED_FILE_BYTES);
            return parseRawFileContent(text, mimeType, streamUri.toString());
        } catch (Exception e) {
            return new SharedFileResult("", null);
        }
    }

    static SharedFileResult parseRawFileContent(String content, String mimeType, String filename) {
        if (content == null || content.trim().isEmpty()) return new SharedFileResult("", null);
        String lowerMime = mimeType == null ? "" : mimeType.toLowerCase(Locale.ROOT);
        String lowerName = filename == null ? "" : filename.toLowerCase(Locale.ROOT);

        // .url Windows / browser shortcut files
        if (lowerName.endsWith(".url") || content.contains("[InternetShortcut]")) {
            Matcher m = URL_SHORTCUT_PATTERN.matcher(content);
            if (m.find()) {
                return new SharedFileResult(m.group(1).trim(), null);
            }
        }

        // Saved offline HTML pages
        if (lowerMime.contains("html") || lowerName.endsWith(".html") || lowerName.endsWith(".htm")
                || content.toLowerCase(Locale.ROOT).contains("<html")) {
            return new SharedFileResult("", WebRecipeParserUtil.parseHtml(content));
        }

        // Plain text: prefer a recipe URL if present, otherwise parse as OCR / recipe card text.
        List<String> urls = LinkParserUtil.extractAllUrls(content);
        if (!urls.isEmpty()) {
            return new SharedFileResult(urls.get(0), null);
        }
        WebRecipeParserUtil.ParsedWebRecipe parsed = OcrImportHelper.toParsedRecipe(content);
        return new SharedFileResult("", parsed);
    }

    private static String readBoundedUtf8(InputStream in, int maxBytes) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int total = 0;
        int read;
        while (total < maxBytes && (read = in.read(buf, 0, Math.min(buf.length, maxBytes - total))) != -1) {
            out.write(buf, 0, read);
            total += read;
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
