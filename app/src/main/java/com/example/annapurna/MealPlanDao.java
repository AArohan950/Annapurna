// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MealPlanDao {

    @Query("SELECT * FROM meal_plans WHERE weekStartDate = :weekStartDate")
    LiveData<List<MealPlanEntity>> getMealPlansForWeekLive(String weekStartDate);

    @Query("SELECT * FROM meal_plans")
    List<MealPlanEntity> getAllMealPlansList();

    @Query("SELECT * FROM meal_plans WHERE weekStartDate = :weekStartDate")
    List<MealPlanEntity> getMealPlansForWeek(String weekStartDate);

    @Query("SELECT * FROM meal_plans WHERE weekStartDate = :weekStartDate AND dayOfWeek = :dayOfWeek")
    List<MealPlanEntity> getMealPlansForDay(String weekStartDate, String dayOfWeek);

    @Query("SELECT * FROM meal_plans WHERE weekStartDate = :weekStartDate AND dayOfWeek = :dayOfWeek AND mealType = :mealType LIMIT 1")
    MealPlanEntity getMealPlan(String weekStartDate, String dayOfWeek, String mealType);

    @Query("SELECT * FROM meal_plans WHERE recipeId = :recipeId")
    List<MealPlanEntity> getMealPlansByRecipeId(int recipeId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrUpdateMealPlan(MealPlanEntity mealPlan);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMealPlans(List<MealPlanEntity> mealPlans);

    @Query("DELETE FROM meal_plans WHERE weekStartDate = :weekStartDate AND dayOfWeek = :dayOfWeek AND mealType = :mealType")
    void deleteMealPlan(String weekStartDate, String dayOfWeek, String mealType);

    @Query("DELETE FROM meal_plans WHERE weekStartDate = :weekStartDate")
    void deleteMealPlansForWeek(String weekStartDate);

    @Query("DELETE FROM meal_plans WHERE recipeId = :recipeId")
    void deleteMealPlansByRecipeId(int recipeId);

    @Query("DELETE FROM meal_plans WHERE recipeId IN (:recipeIds)")
    void deleteMealPlansByRecipeIds(List<Integer> recipeIds);

    @Query("UPDATE meal_plans SET recipeName = :recipeName WHERE recipeId = :recipeId")
    void updateRecipeNameForMealPlans(int recipeId, String recipeName);

    @Query("DELETE FROM meal_plans")
    void clearAllMealPlans();
}
