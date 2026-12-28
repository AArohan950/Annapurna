// SPDX-License-Identifier: MIT
package com.example.annapurna;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.widget.ListView;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import org.json.JSONArray;
import org.json.JSONException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowToast;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = AnnapurnaApp.class, sdk = 35)
public class GroceryJsonExportTest {

    private AnnapurnaApp app;
    private AppDatabase db;
    private ExecutorService executor;

    @Before
    public void setUp() throws Exception {
        app = (AnnapurnaApp) RuntimeEnvironment.getApplication();
        db = AppDatabase.getInstance(app);
        executor = Executors.newSingleThreadExecutor();
        executor.submit(() -> db.groceryDao().deleteAllGroceryItems()).get(5, TimeUnit.SECONDS);
        ShadowLooper.idleMainLooper();
    }

    @After
    public void tearDown() throws Exception {
        if (executor != null) {
            executor.submit(() -> db.groceryDao().deleteAllGroceryItems()).get(5, TimeUnit.SECONDS);
            executor.shutdownNow();
        }
    }

    private static GroceryItemEntity makeItem(int id, String name, boolean purchased) {
        GroceryItemEntity item = new GroceryItemEntity(name, "Manual");
        item.setId(id);
        item.setPurchased(purchased);
        return item;
    }

    private static List<String> parseJsonArray(String json) throws JSONException {
        JSONArray array = new JSONArray(json);
        java.util.ArrayList<String> result = new java.util.ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            result.add(array.getString(i));
        }
        return result;
    }

    private void awaitGroceryRows(int expectedCount) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        LiveData<List<GroceryItemEntity>> liveData = db.groceryDao().getAllGroceryItems();
        Observer<List<GroceryItemEntity>> observer = new Observer<List<GroceryItemEntity>>() {
            @Override
            public void onChanged(List<GroceryItemEntity> items) {
                if (items != null && items.size() == expectedCount) {
                    liveData.removeObserver(this);
                    latch.countDown();
                }
            }
        };
        liveData.observeForever(observer);
        long deadline = System.currentTimeMillis() + 5000L;
        while (latch.getCount() > 0 && System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper();
            latch.await(25, TimeUnit.MILLISECONDS);
        }
        liveData.removeObserver(observer);
        assertEquals("Timed out waiting for Room LiveData update", 0, latch.getCount());
        ShadowLooper.idleMainLooper();
    }

    @Test
    public void formatGroceryShareJson_normalListProducesValidIndentedJson() throws Exception {
        List<GroceryItemEntity> items = Arrays.asList(
                makeItem(1, "Milk", false),
                makeItem(2, "Rice", false),
                makeItem(3, "Onion", false)
        );

        String json = GroceryListActivity.formatGroceryShareJson(items, GroceryListActivity.SORT_DEFAULT);

        assertEquals("[\n  \"Milk\",\n  \"Rice\",\n  \"Onion\"\n]", json);
        assertEquals(Arrays.asList("Milk", "Rice", "Onion"), parseJsonArray(json));
    }

    @Test
    public void formatGroceryShareJson_singleItemProducesSingleElementArray() throws Exception {
        String json = GroceryListActivity.formatGroceryShareJson(
                Collections.singletonList(makeItem(1, "Paneer", false)),
                GroceryListActivity.SORT_DEFAULT
        );

        assertEquals(Collections.singletonList("Paneer"), parseJsonArray(json));
    }

    @Test
    public void formatGroceryShareJson_mixedItemsExportOnlyUnpurchased() throws Exception {
        List<GroceryItemEntity> items = Arrays.asList(
                makeItem(1, "Milk", true),
                makeItem(2, "Rice", false),
                makeItem(3, "Bread", true),
                makeItem(4, "Turmeric", false)
        );

        String json = GroceryListActivity.formatGroceryShareJson(items, GroceryListActivity.SORT_DEFAULT);

        assertEquals(Arrays.asList("Rice", "Turmeric"), parseJsonArray(json));
    }

    @Test
    public void formatGroceryShareJson_emptyNullAndAllPurchasedReturnEmptyString() {
        assertEquals("", GroceryListActivity.formatGroceryShareJson(null, GroceryListActivity.SORT_DEFAULT));
        assertEquals("", GroceryListActivity.formatGroceryShareJson(
                Collections.emptyList(), GroceryListActivity.SORT_DEFAULT));
        assertEquals("", GroceryListActivity.formatGroceryShareJson(
                Arrays.asList(makeItem(1, "Milk", true), makeItem(2, "Eggs", true)),
                GroceryListActivity.SORT_AZ));
    }

    @Test
    public void formatGroceryShareJson_excludesBlankNullAndNullEntities() throws Exception {
        List<GroceryItemEntity> items = Arrays.asList(
                null,
                makeItem(1, null, false),
                makeItem(2, "", false),
                makeItem(3, "   \t\n  ", false),
                makeItem(4, "  Cardamom  ", false)
        );

        String json = GroceryListActivity.formatGroceryShareJson(items, GroceryListActivity.SORT_DEFAULT);

        assertEquals(Collections.singletonList("Cardamom"), parseJsonArray(json));
        assertEquals("", GroceryListActivity.formatGroceryShareJson(
                Arrays.asList(null, makeItem(1, "   ", false), makeItem(2, null, false)),
                GroceryListActivity.SORT_DEFAULT));
    }

    @Test
    public void formatGroceryShareJson_preservesDuplicateUnpurchasedNames() throws Exception {
        List<GroceryItemEntity> items = Arrays.asList(
                makeItem(1, "Milk", false),
                makeItem(2, "Rice", false),
                makeItem(3, "Milk", false),
                makeItem(4, "Rice", true)
        );

        String json = GroceryListActivity.formatGroceryShareJson(items, GroceryListActivity.SORT_DEFAULT);

        assertEquals(Arrays.asList("Milk", "Rice", "Milk"), parseJsonArray(json));
    }

    @Test
    public void formatGroceryShareJson_handlesUnicodeQuotesBackslashesAndNewlines() throws Exception {
        List<String> specialNames = Arrays.asList(
                "दूध",
                "कांदा",
                "દૂધ",
                "பால்",
                "দুধ",
                "Crème fraîche",
                "豆腐",
                "\"Organic\" 'Fresh' Milk",
                "Flour\\Atta",
                "Milk\n2L\r\n\tCold"
        );
        List<GroceryItemEntity> items = new java.util.ArrayList<>();
        for (int i = 0; i < specialNames.size(); i++) {
            items.add(makeItem(i + 1, specialNames.get(i), false));
        }

        String json = GroceryListActivity.formatGroceryShareJson(items, GroceryListActivity.SORT_DEFAULT);

        assertEquals(specialNames, parseJsonArray(json));
    }

    @Test
    public void formatGroceryShareJson_respectsDefaultAndAlphabeticalOrderingWithoutMutatingInput() throws Exception {
        List<GroceryItemEntity> items = Arrays.asList(
                makeItem(1, "zucchini", false),
                makeItem(2, "Apples", true),
                makeItem(3, "banana", false),
                makeItem(4, "Banana", false)
        );

        String defaultJson = GroceryListActivity.formatGroceryShareJson(items, GroceryListActivity.SORT_DEFAULT);
        String azJson = GroceryListActivity.formatGroceryShareJson(items, GroceryListActivity.SORT_AZ);

        assertEquals(Arrays.asList("zucchini", "banana", "Banana"), parseJsonArray(defaultJson));
        assertEquals(Arrays.asList("Banana", "banana", "zucchini"), parseJsonArray(azJson));
        assertEquals(1, items.get(0).getId());
    }

    @Test
    public void plainTextShareFormatter_remainsUnchanged() {
        List<GroceryItemEntity> items = Arrays.asList(
                makeItem(1, "Milk", true),
                makeItem(2, "  Rice  ", false),
                makeItem(3, "Onion", false)
        );
        String body = RecipeScalerUtil.formatGroceryShareBody(
                GroceryGroupingHelper.unpurchasedNames(items),
                "Grocery Shopping List",
                "Shared via Annapurna"
        );
        assertEquals("*Grocery Shopping List*\n\n[ ] Rice\n[ ] Onion\n\nShared via Annapurna", body);
    }

    @Test
    public void shareButton_whenNoUnpurchasedItems_showsToastWithoutDialog() {
        try (ActivityController<GroceryListActivity> controller =
                     Robolectric.buildActivity(GroceryListActivity.class)) {
            GroceryListActivity activity = controller.setup().get();
            ShadowLooper.idleMainLooper();

            activity.findViewById(R.id.btnShareGrocery).performClick();

            assertNull(ShadowAlertDialog.getLatestDialog());
            assertNull(Shadows.shadowOf(app).getNextStartedActivity());
            assertEquals(activity.getString(R.string.toast_no_unpurchased_grocery),
                    ShadowToast.getTextOfLatestToast());
        }
    }

    @Test
    public void shareDialog_supportsPlainTextAndJsonAndPreservesClipboard() throws Exception {
        executor.submit(() -> {
            db.groceryDao().insertGroceryItem(new GroceryItemEntity("Milk", "Manual"));
            db.groceryDao().insertGroceryItem(new GroceryItemEntity("Rice", "Manual"));
            GroceryItemEntity bought = new GroceryItemEntity("Bread", "Manual");
            bought.setPurchased(true);
            db.groceryDao().insertGroceryItem(bought);
            return null;
        }).get(5, TimeUnit.SECONDS);

        try (ActivityController<GroceryListActivity> controller =
                     Robolectric.buildActivity(GroceryListActivity.class)) {
            GroceryListActivity activity = controller.setup().get();
            awaitGroceryRows(3);

            // Clipboard action still copies plain-text checklist (not JSON).
            activity.findViewById(R.id.btnCopyGrocery).performClick();
            ClipboardManager clipboard =
                    (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            assertNotNull(clipboard);
            ClipData clip = clipboard.getPrimaryClip();
            assertNotNull(clip);
            String expectedPlain = RecipeScalerUtil.formatGroceryShareBody(
                    Arrays.asList("Rice", "Milk"),
                    activity.getString(R.string.title_grocery_list),
                    activity.getString(R.string.share_footer));
            assertEquals(expectedPlain, clip.getItemAt(0).getText().toString());

            // Share dialog option 0 preserves plain-text sharing.
            activity.findViewById(R.id.btnShareGrocery).performClick();
            android.app.Dialog plainDialog = ShadowAlertDialog.getLatestDialog();
            assertNotNull(plainDialog);
            assertTrue(plainDialog.isShowing());
            ListView plainListView = plainDialog instanceof androidx.appcompat.app.AlertDialog
                    ? ((androidx.appcompat.app.AlertDialog) plainDialog).getListView()
                    : ((AlertDialog) plainDialog).getListView();
            assertEquals(2, plainListView.getCount());
            assertEquals(activity.getString(R.string.option_share_plain_text),
                    plainListView.getAdapter().getItem(0).toString());
            assertEquals(activity.getString(R.string.option_share_json),
                    plainListView.getAdapter().getItem(1).toString());
            plainListView.performItemClick(plainListView.getAdapter().getView(0, null, plainListView), 0, 0);

            Intent plainChooser = Shadows.shadowOf(app).getNextStartedActivity();
            assertNotNull(plainChooser);
            assertEquals(Intent.ACTION_CHOOSER, plainChooser.getAction());
            Intent plainSend = plainChooser.getParcelableExtra(Intent.EXTRA_INTENT);
            assertNotNull(plainSend);
            assertEquals(Intent.ACTION_SEND, plainSend.getAction());
            assertEquals("text/plain", plainSend.getType());
            assertEquals(expectedPlain, plainSend.getStringExtra(Intent.EXTRA_TEXT));

            // Share dialog option 1 shares valid JSON containing only unpurchased items.
            activity.findViewById(R.id.btnShareGrocery).performClick();
            android.app.Dialog jsonDialog = ShadowAlertDialog.getLatestDialog();
            assertNotNull(jsonDialog);
            ListView jsonListView = jsonDialog instanceof androidx.appcompat.app.AlertDialog
                    ? ((androidx.appcompat.app.AlertDialog) jsonDialog).getListView()
                    : ((AlertDialog) jsonDialog).getListView();
            jsonListView.performItemClick(jsonListView.getAdapter().getView(1, null, jsonListView), 1, 1);

            Intent jsonChooser = Shadows.shadowOf(app).getNextStartedActivity();
            assertNotNull(jsonChooser);
            assertEquals(Intent.ACTION_CHOOSER, jsonChooser.getAction());
            Intent jsonSend = jsonChooser.getParcelableExtra(Intent.EXTRA_INTENT);
            assertNotNull(jsonSend);
            assertEquals(Intent.ACTION_SEND, jsonSend.getAction());
            assertEquals("text/plain", jsonSend.getType());
            assertEquals(activity.getString(R.string.title_grocery_list),
                    jsonSend.getStringExtra(Intent.EXTRA_SUBJECT));
            assertEquals(Arrays.asList("Rice", "Milk"),
                    parseJsonArray(jsonSend.getStringExtra(Intent.EXTRA_TEXT)));
        }
    }

    @Test
    public void shareJsonStrings_areTranslatedAcrossSupportedLocales() {
        String englishTitle = app.getString(R.string.dialog_share_grocery_title);
        String englishOption = app.getString(R.string.option_share_json);
        for (String language : new String[]{"hi", "mr", "gu", "ta", "bn"}) {
            Configuration config = new Configuration(app.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            Context localized = app.createConfigurationContext(config);
            String title = localized.getString(R.string.dialog_share_grocery_title);
            String option = localized.getString(R.string.option_share_json);
            assertTrue("Empty title for " + language, title != null && !title.trim().isEmpty());
            assertTrue("Empty option for " + language, option != null && !option.trim().isEmpty());
            assertTrue("Untranslated title for " + language, !englishTitle.equals(title));
            assertTrue("Untranslated option for " + language, !englishOption.equals(option));
        }
    }
}
