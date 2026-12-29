// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LinkImportFixesTest {

    private Context context;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        ImportQueueStore.clear(context);
    }

    @Test
    public void youtuBeIsNotTreatedAsNetworkShortenerAndNewShortenersMatch() {
        assertFalse(ImportNetworkUtil.isShortenerUrl("https://youtu.be/dQw4w9WgXcQ"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://instagr.am/p/ABC123/"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://buff.ly/abc123"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://ow.ly/xyz789"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://is.gd/recipe"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://shorturl.at/r123"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://on.fb.me/xyz"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://ift.tt/abc"));
    }

    @Test
    public void buildSafeHlParamNormalizesAndRejectsUnsafeTags() {
        assertEquals("&hl=hi", AddRecipeImportHelper.buildSafeHlParam("hi-IN"));
        assertEquals("&hl=mr", AddRecipeImportHelper.buildSafeHlParam(" MR "));
        assertEquals("", AddRecipeImportHelper.buildSafeHlParam("en&evil=1"));
        assertEquals("", AddRecipeImportHelper.buildSafeHlParam("123"));
        assertEquals("", AddRecipeImportHelper.buildSafeHlParam(""));
    }

    @Test
    public void mergeParsedRecipeReplacesShorterNotesWithRicherNotes() {
        WebRecipeParserUtil.ParsedWebRecipe target = new WebRecipeParserUtil.ParsedWebRecipe();
        target.notes = "Short note";
        WebRecipeParserUtil.ParsedWebRecipe source = new WebRecipeParserUtil.ParsedWebRecipe();
        source.notes = "Detailed cooking tips including simmering time, flame control, and garnish options.";
        AddRecipeImportHelper.mergeParsedRecipe(target, source);
        assertEquals(source.notes, target.notes);
    }

    @Test
    public void newPlatformsAreSocialSourcesWithPublicOEmbedWhereSupported() {
        assertTrue(LinkParserUtil.isSocialSource(LinkParserUtil.SOURCE_REDDIT));
        assertTrue(LinkParserUtil.isSocialSource(LinkParserUtil.SOURCE_SUBSTACK));
        assertTrue(LinkParserUtil.isSocialSource(LinkParserUtil.SOURCE_THREADS));
        assertTrue(LinkParserUtil.isSocialSource(LinkParserUtil.SOURCE_VIMEO));
        assertTrue(LinkParserUtil.isSocialSource(LinkParserUtil.SOURCE_DAILYMOTION));

        assertNotNull(LinkParserUtil.getSocialOEmbedUrl(
                "https://vimeo.com/123456789", LinkParserUtil.SOURCE_VIMEO));
        assertNotNull(LinkParserUtil.getSocialOEmbedUrl(
                "https://www.dailymotion.com/video/x8abcd", LinkParserUtil.SOURCE_DAILYMOTION));
        assertNotNull(LinkParserUtil.getSocialOEmbedUrl(
                "https://www.reddit.com/r/recipes/comments/abc123/dal/", LinkParserUtil.SOURCE_REDDIT));
        assertNull(LinkParserUtil.getSocialOEmbedUrl(
                "https://www.threads.net/@chef/post/xyz", LinkParserUtil.SOURCE_THREADS));
    }

    @Test
    public void queueStoreSeparatesPendingAndFailedAndSupportsResetAndClearFailed() {
        String pendingUrl = "https://www.indianhealthyrecipes.com/dal-tadka/";
        String failedUrl = "https://www.indianhealthyrecipes.com/paneer-tikka/";
        assertTrue(ImportQueueStore.enqueue(context, pendingUrl));
        assertTrue(ImportQueueStore.enqueue(context, failedUrl));

        for (int i = 0; i < ImportQueueStore.MAX_AUTO_RETRIES; i++) {
            ImportQueueStore.recordFailure(context, failedUrl, "blocked_403", 0L);
        }

        assertEquals(2, ImportQueueStore.size(context));
        assertEquals(1, ImportQueueStore.pendingCount(context));
        assertEquals(1, ImportQueueStore.failedCount(context));

        ImportQueueStore.resetRetry(context, failedUrl);
        assertEquals(2, ImportQueueStore.pendingCount(context));
        assertEquals(0, ImportQueueStore.failedCount(context));

        for (int i = 0; i < ImportQueueStore.MAX_AUTO_RETRIES; i++) {
            ImportQueueStore.recordFailure(context, failedUrl, "blocked_403", 0L);
        }
        assertEquals(1, ImportQueueStore.clearFailed(context));
        assertEquals(1, ImportQueueStore.size(context));
        assertEquals(1, ImportQueueStore.pendingCount(context));
        assertEquals(0, ImportQueueStore.failedCount(context));
    }
}
