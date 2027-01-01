// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Application;

import androidx.room.Room;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class RecipeRepositoryTest {
    private AppDatabase db;
    private int sourceId;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase.class)
                .allowMainThreadQueries().build();
        sourceId = (int) db.recipeDao().insertRecipe(new RecipeEntity("Dal", "Chef", "Dinner", ""));
    }

    @After
    public void tearDown() {
        db.close();
    }

    private int addLabel(String name) {
        return (int) db.recipeLabelDao().insertLabel(new RecipeLabelEntity(name));
    }

    private int duplicateSource() {
        RecipeEntity source = db.recipeDao().getAllRecipesList().get(0);
        return (int) RecipeRepository.insertDuplicate(
                db, RecipeDetailHelper.duplicateOf(source, "Dal (Copy)"), sourceId);
    }

    @Test
    public void insertDuplicate_copiesSameLabelsAndKeepsOriginalOnes() {
        int family = addLabel("Family");
        int quick = addLabel("Quick");
        db.recipeLabelDao().insertCrossRefs(Arrays.asList(
                new RecipeLabelCrossRef(sourceId, family), new RecipeLabelCrossRef(sourceId, quick)));

        int copyId = duplicateSource();

        for (int id : new int[]{sourceId, copyId}) {
            List<RecipeLabelEntity> labels = db.recipeLabelDao().getLabelsForRecipeList(id);
            assertEquals(2, labels.size());
            assertEquals(family, labels.get(0).getId());
            assertEquals(quick, labels.get(1).getId());
        }
    }

    @Test
    public void insertDuplicate_withoutLabelsAddsNone() {
        int copyId = duplicateSource();

        assertEquals(2, db.recipeDao().getAllRecipesList().size());
        assertTrue(db.recipeLabelDao().getCrossRefsForRecipe(copyId).isEmpty());
    }
}
