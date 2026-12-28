// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.Locale;

/**
 * Focused helper extracted from {@link WebRecipeParserUtil} for detecting
 * login/consent walls and pulling basic OpenGraph / HTML metadata tags.
 */
public final class SocialHtmlMetaExtractor {

    private SocialHtmlMetaExtractor() {
    }

    public static boolean looksLikeWallOrBlock(String html) {
        if (html == null || html.isEmpty()) return false;
        return WebRecipeParserUtil.isBlockedOrLoginWallHtml(html.toLowerCase(Locale.ROOT));
    }

    public static String extractOgContent(String html, String propertyName) {
        if (html == null || propertyName == null || html.isEmpty()) return "";
        String lower = html.toLowerCase(Locale.ROOT);
        String needle = propertyName.toLowerCase(Locale.ROOT);
        int from = 0;
        while (from < lower.length()) {
            int meta = lower.indexOf("<meta", from);
            if (meta < 0) break;
            int end = html.indexOf('>', meta + 5);
            if (end < 0) break;
            String tag = html.substring(meta, end + 1);
            String tagLower = lower.substring(meta, end + 1);
            from = end + 1;
            if (tagLower.contains("\"" + needle + "\"") || tagLower.contains("'" + needle + "'")) {
                String content = readAttr(tag, tagLower, "content");
                if (!content.isEmpty()) return content;
            }
        }
        return "";
    }

    private static String readAttr(String tag, String tagLower, String attrName) {
        String target = attrName + "=";
        int idx = tagLower.indexOf(target);
        if (idx < 0) return "";
        int pos = idx + target.length();
        while (pos < tag.length() && Character.isWhitespace(tag.charAt(pos))) pos++;
        if (pos >= tag.length()) return "";
        char quote = tag.charAt(pos);
        if (quote == '"' || quote == '\'') {
            int end = tag.indexOf(quote, pos + 1);
            return end > pos ? tag.substring(pos + 1, end).trim() : "";
        }
        int end = pos;
        while (end < tag.length() && !Character.isWhitespace(tag.charAt(end)) && tag.charAt(end) != '>') {
            end++;
        }
        return tag.substring(pos, end).trim();
    }
}
