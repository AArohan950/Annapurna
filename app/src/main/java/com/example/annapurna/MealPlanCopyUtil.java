// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class MealPlanCopyUtil {

    private MealPlanCopyUtil() {
    }

    public static CopyPlan createCopyPlan(
            List<MealPlanEntity> sourcePlans,
            List<MealPlanEntity> destinationSnapshot,
            String destinationWeek,
            boolean overwriteExisting
    ) {
        List<MealPlanEntity> snapshot = new ArrayList<>(destinationSnapshot);
        Map<String, MealPlanEntity> destinationBySlot = indexBySlot(snapshot);
        List<MealPlanEntity> plansToCopy = new ArrayList<>();
        for (MealPlanEntity source : sourcePlans) {
            if (overwriteExisting || !destinationBySlot.containsKey(slotKey(source))) {
                plansToCopy.add(new MealPlanEntity(
                        destinationWeek,
                        source.getDayOfWeek(),
                        source.getMealType(),
                        source.getRecipeId(),
                        source.getRecipeName()
                ));
            }
        }
        return new CopyPlan(snapshot, plansToCopy);
    }

    public static boolean samePlans(List<MealPlanEntity> first, List<MealPlanEntity> second) {
        if (first.size() != second.size()) {
            return false;
        }
        Map<String, MealPlanEntity> firstBySlot = indexBySlot(first);
        Map<String, MealPlanEntity> secondBySlot = indexBySlot(second);
        if (!firstBySlot.keySet().equals(secondBySlot.keySet())) {
            return false;
        }
        for (String slot : firstBySlot.keySet()) {
            MealPlanEntity a = firstBySlot.get(slot);
            MealPlanEntity b = secondBySlot.get(slot);
            if (a.getRecipeId() != b.getRecipeId()
                    || !Objects.equals(a.getRecipeName(), b.getRecipeName())) {
                return false;
            }
        }
        return true;
    }

    public static List<UndoChange> getUndoChanges(
            CopyPlan copyPlan,
            List<MealPlanEntity> currentDestination
    ) {
        Map<String, MealPlanEntity> snapshotBySlot = indexBySlot(copyPlan.destinationSnapshot);
        Map<String, MealPlanEntity> currentBySlot = indexBySlot(currentDestination);
        List<UndoChange> changes = new ArrayList<>();
        for (MealPlanEntity copied : copyPlan.plansToCopy) {
            String key = slotKey(copied);
            MealPlanEntity current = currentBySlot.get(key);
            if (current != null
                    && current.getRecipeId() == copied.getRecipeId()
                    && Objects.equals(current.getRecipeName(), copied.getRecipeName())) {
                changes.add(new UndoChange(copied.getDayOfWeek(), copied.getMealType(), snapshotBySlot.get(key)));
            }
        }
        return changes;
    }

    private static Map<String, MealPlanEntity> indexBySlot(List<MealPlanEntity> plans) {
        Map<String, MealPlanEntity> result = new HashMap<>();
        for (MealPlanEntity plan : plans) {
            result.put(slotKey(plan), plan);
        }
        return result;
    }

    private static String slotKey(MealPlanEntity plan) {
        return String.valueOf(plan.getDayOfWeek()) + '\u0000' + String.valueOf(plan.getMealType());
    }

    public static final class CopyPlan {
        private final List<MealPlanEntity> destinationSnapshot;
        private final List<MealPlanEntity> plansToCopy;

        private CopyPlan(List<MealPlanEntity> destinationSnapshot, List<MealPlanEntity> plansToCopy) {
            this.destinationSnapshot = destinationSnapshot;
            this.plansToCopy = plansToCopy;
        }

        public List<MealPlanEntity> getDestinationSnapshot() {
            return destinationSnapshot;
        }

        public List<MealPlanEntity> getPlansToCopy() {
            return plansToCopy;
        }
    }

    public static final class UndoChange {
        private final String dayOfWeek;
        private final String mealType;
        private final MealPlanEntity previousPlan;

        private UndoChange(String dayOfWeek, String mealType, MealPlanEntity previousPlan) {
            this.dayOfWeek = dayOfWeek;
            this.mealType = mealType;
            this.previousPlan = previousPlan;
        }

        public String getDayOfWeek() {
            return dayOfWeek;
        }

        public String getMealType() {
            return mealType;
        }

        public MealPlanEntity getPreviousPlan() {
            return previousPlan;
        }
    }
}
