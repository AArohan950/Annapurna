// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Computes daily and weekly nutrition totals and filters meal plans by
 * grocery generation scope (Today, Next 3 days, Entire week).
 */
public final class MealPlannerNutritionHelper {

    public static final String SCOPE_TODAY = "TODAY";
    public static final String SCOPE_NEXT_3_DAYS = "NEXT_3_DAYS";
    public static final String SCOPE_WEEK = "WEEK";

    private static final List<String> DAYS = Arrays.asList(
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    );

    public static final class NutritionTotals {
        public final double calories;
        public final double protein;
        public final double carbs;
        public final double fats;
        public final double fiber;

        public NutritionTotals(double calories, double protein, double carbs, double fats, double fiber) {
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fats = fats;
            this.fiber = fiber;
        }

        public String summaryText() {
            return String.format(Locale.ROOT,
                    "%.0f kcal | %.0fg P | %.0fg C | %.0fg F | %.0fg Fib",
                    calories, protein, carbs, fats, fiber);
        }
    }

    private MealPlannerNutritionHelper() {
    }

    public static NutritionTotals computeTotals(
            List<MealPlanEntity> plans, Map<Integer, RecipeEntity> recipesById) {
        double cal = 0, pro = 0, carb = 0, fat = 0, fib = 0;
        if (plans != null && recipesById != null) {
            for (MealPlanEntity plan : plans) {
                if (plan == null) continue;
                RecipeEntity recipe = recipesById.get(plan.getRecipeId());
                if (recipe == null) continue;
                cal += parseNum(recipe.getCalories());
                pro += parseNum(recipe.getProtein());
                carb += parseNum(recipe.getCarbs());
                fat += parseNum(recipe.getFats());
                fib += parseNum(recipe.getFiber());
            }
        }
        return new NutritionTotals(cal, pro, carb, fat, fib);
    }

    public static List<MealPlanEntity> filterByScope(
            List<MealPlanEntity> allPlans, String scope, String todayDayName) {
        List<MealPlanEntity> out = new ArrayList<>();
        if (allPlans == null || allPlans.isEmpty()) return out;
        if (SCOPE_WEEK.equals(scope)) {
            out.addAll(allPlans);
            return out;
        }
        int todayIdx = indexOfDay(todayDayName);
        if (todayIdx < 0) {
            out.addAll(allPlans);
            return out;
        }
        int span = SCOPE_TODAY.equals(scope) ? 1 : 3;
        List<String> allowedDays = new ArrayList<>();
        for (int i = 0; i < span; i++) {
            allowedDays.add(DAYS.get((todayIdx + i) % DAYS.size()).toLowerCase(Locale.ROOT));
        }
        for (MealPlanEntity plan : allPlans) {
            if (plan != null && plan.getDayOfWeek() != null
                    && allowedDays.contains(plan.getDayOfWeek().trim().toLowerCase(Locale.ROOT))) {
                out.add(plan);
            }
        }
        return out;
    }

    private static int indexOfDay(String dayName) {
        if (dayName == null) return -1;
        String target = dayName.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < DAYS.size(); i++) {
            if (DAYS.get(i).toLowerCase(Locale.ROOT).equals(target)) return i;
        }
        return -1;
    }

    private static double parseNum(String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0.0;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
