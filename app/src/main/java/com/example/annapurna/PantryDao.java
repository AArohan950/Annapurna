// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PantryDao {

    @Query("SELECT * FROM pantry_items ORDER BY isAvailable DESC, id DESC")
    LiveData<List<PantryItemEntity>> getAllPantryItems();

    @Query("SELECT * FROM pantry_items WHERE isAvailable = 1")
    List<PantryItemEntity> getAvailablePantryItemsList();

    @Query("SELECT * FROM pantry_items ORDER BY isAvailable DESC, id DESC")
    List<PantryItemEntity> getAllPantryItemsList();

    @Query("SELECT name FROM pantry_items WHERE name IS NOT NULL")
    List<String> getNames();

    @Query("SELECT id FROM pantry_items")
    List<Integer> getIds();

    @Query("SELECT * FROM pantry_items WHERE expiryDateMillis IS NOT NULL "
            + "AND expiryDateMillis < :startOfTodayMillis ORDER BY isAvailable DESC, id DESC")
    List<PantryItemEntity> getExpiredItems(long startOfTodayMillis);

    // Do not replace the previous Unicode case-insensitive matching with SQLite NOCASE.
    default boolean hasName(String name) {
        if (name == null) return false;
        for (String existing : getNames()) {
            if (existing.trim().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    @Query("SELECT * FROM pantry_items WHERE isAvailable = 1 "
            + "AND expiryDateMillis IS NOT NULL AND expiryDateMillis <= :thresholdMillis "
            + "ORDER BY expiryDateMillis ASC, id ASC")
    List<PantryItemEntity> getExpiringPantryItemsList(long thresholdMillis);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertPantryItem(PantryItemEntity item);

    @Query("SELECT * FROM pantry_items WHERE id = :id")
    PantryItemEntity findPantryItem(int id);

    @Query("UPDATE pantry_items SET quantity = :quantity WHERE id = :id")
    int updateQuantity(int id, String quantity);
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertPantryItems(List<PantryItemEntity> items);

    @Update
    void updatePantryItem(PantryItemEntity item);

    @Delete
    void deletePantryItem(PantryItemEntity item);

    /** Pass the start of today, so items expiring today are kept (see {@link PantryExpiryUtil#isExpired}). */
    @Query("DELETE FROM pantry_items "
            + "WHERE expiryDateMillis IS NOT NULL AND expiryDateMillis < :startOfTodayMillis")
    void deleteExpiredItems(long startOfTodayMillis);

    @Query("DELETE FROM pantry_items")
    void deleteAllPantryItems();
}
