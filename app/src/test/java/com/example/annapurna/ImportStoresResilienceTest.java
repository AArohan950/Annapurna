// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ImportStoresResilienceTest {

    private Context context;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        ImportQueueStore.clear(context);
        ImportHistoryStore.clear(context);
        ImportDiagnosticsStore.clear(context);
    }

    @Test
    public void queueStoreDeduplicatesCanonicalUrlsTracksRetriesAndCapsSize() {
        assertTrue(ImportQueueStore.enqueue(context, "https://youtu.be/dQw4w9WgXcQ"));
        assertFalse(ImportQueueStore.enqueue(context, "https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=abc"));
        ImportQueueStore.recordFailure(context, "https://youtu.be/dQw4w9WgXcQ", "rate_limited_429", 5000L);
        List<ImportQueueStore.QueuedItem> items = ImportQueueStore.queuedItems(context);
        assertEquals(1, items.size());
        assertEquals(1, items.get(0).retryCount);
        assertEquals("rate_limited_429", items.get(0).lastFailureReason);
        assertTrue(items.get(0).nextRetryAfterMillis > 0);

        for (int i = 0; i < 60; i++) {
            ImportQueueStore.enqueue(context, "https://example.com/recipe-" + i);
        }
        assertEquals(ImportQueueStore.MAX_QUEUED, ImportQueueStore.size(context));
    }

    @Test
    public void historyStoreSearchesFiltersAndRecoversFromCorruptJson() {
        assertTrue(ImportHistoryStore.decode("{corrupt").isEmpty());
        for (int i = 1; i <= 55; i++) {
            ImportHistoryStore.record(context, new ImportHistoryStore.Entry(
                    i, "Recipe " + i, "https://example.com/r/" + i,
                    i % 2 == 0 ? "YOUTUBE" : "INSTAGRAM", i * 1000L));
        }
        assertEquals(ImportHistoryStore.MAX_ENTRIES, ImportHistoryStore.list(context).size());
        List<ImportHistoryStore.Entry> ytOnly = ImportHistoryStore.search(context, "Recipe 5", "YOUTUBE");
        assertFalse(ytOnly.isEmpty());
        for (ImportHistoryStore.Entry e : ytOnly) {
            assertEquals("YOUTUBE", e.source);
        }
        String rollback = ImportHistoryStore.createImportMetadataRollbackPayload(ytOnly.get(0));
        assertTrue(rollback.contains("\"recipeId\""));
    }

    @Test
    public void diagnosticsStoreMaintainsFiveEntryRingBuffer() {
        for (int i = 0; i < 8; i++) {
            ImportDiagnosticsStore.record(context, new ImportDiagnosticsStore.DiagnosticEntry(
                    i * 1000L, "host" + i + ".com", 200, "json_ld", "UTF-8", 120L, "ok"));
        }
        List<ImportDiagnosticsStore.DiagnosticEntry> list = ImportDiagnosticsStore.list(context);
        assertEquals(ImportDiagnosticsStore.MAX_ENTRIES, list.size());
        assertEquals("host7.com", list.get(0).host);
    }

    @Test
    public void openFoodFactsParserConvertsSodiumToMilligrams() {
        String json = "{\"products\":[{\"product_name\":\"Protein Oats\",\"brands\":\"Quaker\","
                + "\"nutriments\":{\"energy-kcal_100g\":380,\"proteins_100g\":22,"
                + "\"carbohydrates_100g\":58,\"fat_100g\":6,\"fiber_100g\":9,\"sodium_100g\":0.2}}]}";
        List<OpenFoodFactsLookupHelper.ProductMacro> list = OpenFoodFactsLookupHelper.parseSearchJson(json);
        assertEquals(1, list.size());
        assertEquals(200.0, list.get(0).sodiumMgPer100g, 0.1);
        CustomIngredientStore.save(context, list.get(0).toCustomEntry());
        assertFalse(CustomIngredientStore.list(context).isEmpty());
    }
}
