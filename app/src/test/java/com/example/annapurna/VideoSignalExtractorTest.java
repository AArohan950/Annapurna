// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class VideoSignalExtractorTest {

    @Test
    public void parsesCompactMacroShorthandAndSanityChecks() {
        VideoSignalExtractor.MacroSignals m = VideoSignalExtractor.extractMacrosFromText(
                "Macros per bowl: 350 kcal | 28P / 35C / 11F", 2, "creator_description");
        assertEquals("350", m.calories);
        assertEquals("28", m.protein);
        assertEquals("35", m.carbs);
        assertEquals("11", m.fats);
        assertTrue(m.passesCalorieSanity);
    }

    @Test
    public void parsesRangesPercentageSplitsAndBatchNormalization() {
        VideoSignalExtractor.MacroSignals range = VideoSignalExtractor.extractMacrosFromText(
                "Calories: 300 to 350\nProtein: 25-30g\nCarbs: 30g\nFat: 10g\nFiber: 6g\nSodium: 420mg",
                2, "creator_description");
        assertEquals("325", range.calories);
        assertEquals("27.5", range.protein);
        assertEquals("6", range.fiber);
        assertEquals("420", range.sodium);
        assertTrue(range.originalRangeNote.contains("300 to 350"));

        VideoSignalExtractor.MacroSignals pct = VideoSignalExtractor.extractMacrosFromText(
                "Entire recipe: 1000 kcal, 40% carbs, 30% protein, 30% fat", 2, "creator_description");
        assertEquals("500", pct.calories);
        assertEquals("37.5", pct.protein);
        assertEquals("50", pct.carbs);
        assertEquals("16.7", pct.fats);
    }

    @Test
    public void parsesHindiMacroLabels() {
        VideoSignalExtractor.MacroSignals hi = VideoSignalExtractor.extractMacrosFromText(
                "कैलोरी: 280\nप्रोटीन: 14g\nकार्बोहाइड्रेट: 40g\nवसा: 7g\nफाइबर: 8g",
                1, "creator_description");
        assertEquals("280", hi.calories);
        assertEquals("14", hi.protein);
        assertEquals("40", hi.carbs);
        assertEquals("7", hi.fats);
        assertEquals("8", hi.fiber);
    }

    @Test
    public void stripsSponsorsAndDeduplicatesBilingualBlocks() {
        String raw = "Ingredients:\n200g paneer\n1 cup dahi\n\nProducts I use:\nhttps://amzn.to/abc\n\n---\n"
                + "सामग्री:\n200 ग्राम पनीर\n1 कप दही\nआधा चम्मच हल्दी\nथोड़ा सा धनिया";
        String stripped = VideoSignalExtractor.stripSponsorAndAffiliateBlocks(raw);
        assertFalse(stripped.contains("amzn.to"));
        String deduped = VideoSignalExtractor.deduplicateBilingualDescription(stripped, "en");
        assertTrue(deduped.contains("paneer"));
        assertFalse(deduped.contains("पनीर"));
    }

    @Test
    public void extractsCulinarySignalsLinkedBlogAndChapters() {
        String desc = "Makes 12 laddoos! High protein vegan Diwali snack under 100 rupees.\n"
                + "Pressure cook for 3 whistles on low flame, air fry at 180C for 12 mins.\n"
                + "Full recipe: https://www.myfoodblog.com/besan-laddoo/\n"
                + "Serve with https://www.youtube.com/watch?v=dQw4w9WgXcQ";
        VideoSignalExtractor.CulinarySignals s = VideoSignalExtractor.extractCulinarySignals(
                desc, "https://www.youtube.com/shorts/dQw4w9WgXcQ");
        assertTrue(s.isVerticalVideo);
        assertEquals("12 laddoos", s.yieldText);
        assertEquals("https://www.myfoodblog.com/besan-laddoo/", s.linkedBlogUrl);
        assertTrue(s.dietaryTags.contains("vegan"));
        assertTrue(s.dietaryTags.contains("high protein"));
        assertTrue(s.cookware.contains("pressure cooker"));
        assertTrue(s.cookware.contains("air fryer"));
        assertTrue(s.whistleNote.toLowerCase().contains("3 whistles"));
        assertEquals(12, s.detectedCookMinutes);
        assertTrue(s.occasionHint.contains("diwali"));

        String ytHtml = "{\"macroMarkersListItemRenderer\":{\"title\":{\"simpleText\":\"Intro\"},\"startTimeSeconds\":0}}"
                + "{\"macroMarkersListItemRenderer\":{\"title\":{\"simpleText\":\"Temper spices\"},\"startTimeSeconds\":35}}";
        List<VideoSignalExtractor.ChapterMarker> chapters = VideoSignalExtractor.extractYouTubeChapters(ytHtml);
        assertEquals(2, chapters.size());
        assertEquals(35, VideoSignalExtractor.detectIntroSkipSeconds(chapters));
    }

    @Test
    public void ranksCaptionTracksAndParsesXmlAndJson3Transcripts() {
        String html = "\"captionTracks\":["
                + "{\"baseUrl\":\"https://yt.example/auto-en\",\"languageCode\":\"en\",\"kind\":\"asr\"},"
                + "{\"baseUrl\":\"https://yt.example/manual-hi\",\"languageCode\":\"hi\"}"
                + "]";
        List<VideoSignalExtractor.CaptionTrack> ranked =
                VideoSignalExtractor.extractYouTubeCaptionTracks(html, "hi");
        assertEquals(2, ranked.size());
        assertEquals("hi", ranked.get(0).languageCode);
        assertFalse(ranked.get(0).isAutoGenerated);

        String xml = "<transcript><text start=\"0\">Take 200g paneer</text><text start=\"2\">350 calories</text></transcript>";
        assertTrue(VideoSignalExtractor.parseTimedTextTranscript(xml).contains("350 calories"));

        String json3 = "{\"events\":[{\"segs\":[{\"utf8\":\"Add 1 tbsp ghee\"}]}]}";
        assertEquals("Add 1 tbsp ghee", VideoSignalExtractor.parseTimedTextTranscript(json3));
    }
}
