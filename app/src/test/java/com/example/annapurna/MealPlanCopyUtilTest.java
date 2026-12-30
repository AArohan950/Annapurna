// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MealPlanCopyUtilTest {

    private static final String SOURCE_WEEK = "2026-12-14";
    private static final String DESTINATION_WEEK = "2026-12-21";

    @Test
    public void copyPlanCopiesRecipeReferencesAndLeavesEmptySourceSlotsAlone() {
        MealPlanEntity source = plan(SOURCE_WEEK, "Monday", "Breakfast", 41, "Poha");
        MealPlanEntity destination = plan(DESTINATION_WEEK, "Tuesday", "Lunch", 18, "Dal");

        MealPlanCopyUtil.CopyPlan copy = MealPlanCopyUtil.createCopyPlan(
                Collections.singletonList(source),
                Collections.singletonList(destination),
                DESTINATION_WEEK,
                false
        );

        assertEquals(1, copy.getPlansToCopy().size());
        MealPlanEntity copied = copy.getPlansToCopy().get(0);
        assertEquals(DESTINATION_WEEK, copied.getWeekStartDate());
        assertEquals(source.getDayOfWeek(), copied.getDayOfWeek());
        assertEquals(source.getMealType(), copied.getMealType());
        assertEquals(source.getRecipeId(), copied.getRecipeId());
        assertEquals(source.getRecipeName(), copied.getRecipeName());
        assertEquals(1, copy.getDestinationSnapshot().size());
        assertEquals(destination.getMealType(), copy.getDestinationSnapshot().get(0).getMealType());
    }

    @Test
    public void defaultCopyKeepsConflictsAndOverwriteUsesSourceRecipeReference() {
        MealPlanEntity sourceConflict = plan(SOURCE_WEEK, "Monday", "Dinner", 41, "Poha");
        MealPlanEntity sourceEmpty = plan(SOURCE_WEEK, "Tuesday", "Lunch", 52, "Dal");
        MealPlanEntity existing = plan(DESTINATION_WEEK, "Monday", "Dinner", 99, "Khichdi");
        List<MealPlanEntity> source = Arrays.asList(sourceConflict, sourceEmpty);
        List<MealPlanEntity> destination = Collections.singletonList(existing);

        MealPlanCopyUtil.CopyPlan keepExisting = MealPlanCopyUtil.createCopyPlan(
                source, destination, DESTINATION_WEEK, false);
        assertEquals(1, keepExisting.getPlansToCopy().size());
        assertEquals(52, keepExisting.getPlansToCopy().get(0).getRecipeId());

        MealPlanCopyUtil.CopyPlan overwrite = MealPlanCopyUtil.createCopyPlan(
                source, destination, DESTINATION_WEEK, true);
        assertEquals(2, overwrite.getPlansToCopy().size());
        MealPlanEntity replacement = overwrite.getPlansToCopy().get(0);
        assertEquals(41, replacement.getRecipeId());
        assertEquals("Poha", replacement.getRecipeName());
    }

    @Test
    public void emptySourceCreatesNoWrites() {
        MealPlanEntity destination = plan(DESTINATION_WEEK, "Monday", "Breakfast", 18, "Dal");

        MealPlanCopyUtil.CopyPlan copy = MealPlanCopyUtil.createCopyPlan(
                Collections.emptyList(),
                Collections.singletonList(destination),
                DESTINATION_WEEK,
                true
        );

        assertTrue(copy.getPlansToCopy().isEmpty());
        assertEquals(1, copy.getDestinationSnapshot().size());
        assertEquals(18, copy.getDestinationSnapshot().get(0).getRecipeId());
    }

    @Test
    public void previewDoesNotMutateDestinationWhenUserCancels() {
        MealPlanEntity existing = plan(DESTINATION_WEEK, "Monday", "Breakfast", 18, "Dal");
        List<MealPlanEntity> destination = Collections.singletonList(existing);

        MealPlanCopyUtil.createCopyPlan(
                Collections.singletonList(plan(SOURCE_WEEK, "Monday", "Breakfast", 41, "Poha")),
                destination,
                DESTINATION_WEEK,
                false
        );

        assertEquals(1, destination.size());
        assertEquals(18, destination.get(0).getRecipeId());
        assertEquals("Dal", destination.get(0).getRecipeName());
    }

    @Test
    public void sourceOrDestinationChangesInvalidatePreviewBeforeCopy() {
        MealPlanEntity source = plan(SOURCE_WEEK, "Monday", "Breakfast", 41, "Poha");
        MealPlanEntity changedSource = plan(SOURCE_WEEK, "Monday", "Breakfast", 42, "Upma");
        MealPlanEntity destination = plan(DESTINATION_WEEK, "Tuesday", "Lunch", 18, "Dal");
        MealPlanEntity changedDestination = plan(DESTINATION_WEEK, "Tuesday", "Lunch", 19, "Khichdi");

        assertFalse(MealPlanCopyUtil.samePlans(
                Collections.singletonList(source), Collections.singletonList(changedSource)));
        assertFalse(MealPlanCopyUtil.samePlans(
                Collections.singletonList(destination), Collections.singletonList(changedDestination)));
    }

    @Test
    public void undoRestoresSnapshotAndDoesNotRevertLaterUserEdits() {
        MealPlanEntity overwritten = plan(DESTINATION_WEEK, "Monday", "Dinner", 99, "Khichdi");
        overwritten.setId(7);
        MealPlanCopyUtil.CopyPlan copy = MealPlanCopyUtil.createCopyPlan(
                Arrays.asList(
                        plan(SOURCE_WEEK, "Monday", "Dinner", 41, "Poha"),
                        plan(SOURCE_WEEK, "Tuesday", "Lunch", 52, "Dal"),
                        plan(SOURCE_WEEK, "Wednesday", "Breakfast", 60, "Upma")
                ),
                Collections.singletonList(overwritten),
                DESTINATION_WEEK,
                true
        );

        MealPlanEntity currentOverwrite = plan(DESTINATION_WEEK, "Monday", "Dinner", 41, "Poha");
        MealPlanEntity copiedIntoEmptySlot = plan(DESTINATION_WEEK, "Tuesday", "Lunch", 52, "Dal");
        MealPlanEntity changedAfterCopy = plan(DESTINATION_WEEK, "Wednesday", "Breakfast", 88, "Idli");
        List<MealPlanCopyUtil.UndoChange> changes = MealPlanCopyUtil.getUndoChanges(
                copy, Arrays.asList(currentOverwrite, copiedIntoEmptySlot, changedAfterCopy));

        assertEquals(2, changes.size());
        assertEquals("Monday", changes.get(0).getDayOfWeek());
        assertEquals("Dinner", changes.get(0).getMealType());
        assertEquals(99, changes.get(0).getPreviousPlan().getRecipeId());
        assertEquals("Tuesday", changes.get(1).getDayOfWeek());
        assertNull(changes.get(1).getPreviousPlan());
    }

    private static MealPlanEntity plan(String week, String day, String meal, int recipeId, String name) {
        return new MealPlanEntity(week, day, meal, recipeId, name);
    }
}
