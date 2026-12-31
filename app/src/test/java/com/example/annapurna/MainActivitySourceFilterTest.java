// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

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

import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class MainActivitySourceFilterTest {

    private AppDatabase db;

    private static void runOffMainThread(Runnable work) throws InterruptedException {
        Thread thread = new Thread(work);
        thread.start();
        thread.join(5000);
    }

    private static void awaitCondition(BooleanSupplier condition, String failureMessage)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(25);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(failureMessage, condition.getAsBoolean());
    }

    @Before
    public void setUp() throws InterruptedException {
        Application app = RuntimeEnvironment.getApplication();
        db = AppDatabase.getInstance(app);
        runOffMainThread(db::clearAllTables);
    }

    @After
    public void tearDown() throws InterruptedException {
        runOffMainThread(db::clearAllTables);
    }

    @Test
    public void sourceFilterChips_filterByPlatformCombineWithSearchAndExposeTalkBackState()
            throws InterruptedException {
        runOffMainThread(() -> {
            RecipeEntity yt = new RecipeEntity("YouTube Paneer", "Chef A", "Main Course",
                    "https://www.youtube.com/watch?v=dQw4w9WgXcQ");
            yt.setVideoSource(LinkParserUtil.SOURCE_YOUTUBE);
            db.recipeDao().insertRecipe(yt);

            RecipeEntity ig = new RecipeEntity("Instagram Reel Pasta", "Chef B", "Main Course",
                    "https://www.instagram.com/reel/ABC123def/");
            ig.setVideoSource(LinkParserUtil.SOURCE_INSTAGRAM);
            db.recipeDao().insertRecipe(ig);

            RecipeEntity web = new RecipeEntity("Unknown Blog Curry", "Chef C", "Main Course",
                    "https://unknown-recipe-site.example/curry");
            db.recipeDao().insertRecipe(web);

            RecipeEntity manual = new RecipeEntity("Family Dal", "Dadi", "Main Course", "");
            db.recipeDao().insertRecipe(manual);
        });

        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class)) {
            MainActivity activity = controller.setup().get();
            RecyclerView rvRecipes = activity.findViewById(R.id.rvRecipes);
            ChipGroup chipGroupSources = activity.findViewById(R.id.chipGroupSources);
            Chip chipAll = activity.findViewById(R.id.chipSourceAll);
            Chip chipYouTube = activity.findViewById(R.id.chipSourceYouTube);
            Chip chipInstagram = activity.findViewById(R.id.chipSourceInstagram);
            Chip chipWeb = activity.findViewById(R.id.chipSourceWeb);
            Chip chipManual = activity.findViewById(R.id.chipSourceManual);
            EditText etSearch = activity.findViewById(R.id.etSearch);

            awaitCondition(
                    () -> rvRecipes.getAdapter() != null && rvRecipes.getAdapter().getItemCount() == 4,
                    "Expected all 4 recipes to load"
            );

            assertEquals(View.VISIBLE, chipGroupSources.getVisibility());
            assertTrue(chipAll.isChecked());
            assertEquals(activity.getString(R.string.a11y_filter_selected),
                    ViewCompat.getStateDescription(chipAll));
            assertEquals(activity.getString(R.string.a11y_filter_not_selected),
                    ViewCompat.getStateDescription(chipYouTube));

            chipGroupSources.check(R.id.chipSourceYouTube);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, rvRecipes.getAdapter().getItemCount());
            assertTrue(chipYouTube.isChecked());
            assertFalse(chipAll.isChecked());
            assertEquals(activity.getString(R.string.a11y_filter_selected),
                    ViewCompat.getStateDescription(chipYouTube));
            assertEquals(activity.getString(R.string.a11y_filter_not_selected),
                    ViewCompat.getStateDescription(chipAll));

            chipGroupSources.check(R.id.chipSourceInstagram);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, rvRecipes.getAdapter().getItemCount());

            chipGroupSources.check(R.id.chipSourceWeb);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, rvRecipes.getAdapter().getItemCount());

            chipGroupSources.check(R.id.chipSourceManual);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, rvRecipes.getAdapter().getItemCount());

            // Combine source chip with search text.
            etSearch.setText("Dal");
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, rvRecipes.getAdapter().getItemCount());

            etSearch.setText("Paneer");
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(0, rvRecipes.getAdapter().getItemCount());
        }
    }

    @Test
    public void emptySourceFilterResult_showsClearMessageAndResetsFilters()
            throws InterruptedException {
        runOffMainThread(() -> {
            RecipeEntity manual = new RecipeEntity("Family Dal", "Dadi", "Main Course", "");
            db.recipeDao().insertRecipe(manual);
        });

        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class)) {
            MainActivity activity = controller.setup().get();
            RecyclerView rvRecipes = activity.findViewById(R.id.rvRecipes);
            ChipGroup chipGroupSources = activity.findViewById(R.id.chipGroupSources);
            View emptyState = activity.findViewById(R.id.layoutEmptyState);
            View btnClear = activity.findViewById(R.id.btnClearFilters);
            TextView emptyTitle = activity.findViewById(R.id.txtEmptyTitle);
            TextView emptySubtitle = activity.findViewById(R.id.txtEmptySubtitle);

            awaitCondition(
                    () -> rvRecipes.getAdapter() != null && rvRecipes.getAdapter().getItemCount() == 1,
                    "Expected 1 recipe to load"
            );

            chipGroupSources.check(R.id.chipSourceInstagram);
            Shadows.shadowOf(Looper.getMainLooper()).idle();

            assertEquals(View.GONE, rvRecipes.getVisibility());
            assertEquals(View.VISIBLE, emptyState.getVisibility());
            assertEquals(View.VISIBLE, btnClear.getVisibility());
            assertEquals(activity.getString(R.string.empty_filtered_title),
                    emptyTitle.getText().toString());
            assertEquals(
                    activity.getString(R.string.empty_source_filtered_subtitle,
                            activity.getString(R.string.source_filter_instagram)),
                    emptySubtitle.getText().toString());

            btnClear.performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idle();

            assertEquals(R.id.chipSourceAll, chipGroupSources.getCheckedChipId());
            assertEquals(View.VISIBLE, rvRecipes.getVisibility());
            assertEquals(View.GONE, emptyState.getVisibility());
            assertEquals(1, rvRecipes.getAdapter().getItemCount());
        }
    }
}
