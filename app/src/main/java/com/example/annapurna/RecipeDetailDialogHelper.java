// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Dialog helper extracted from {@link RecipeDetailActivity} for original
 * translation viewing and post cooking pantry staple deduction.
 */
public final class RecipeDetailDialogHelper {

    public interface PantryDeductCallback {
        void onMarkItemsUsed(List<PantryItemEntity> selected);
    }

    private RecipeDetailDialogHelper() {
    }

    public static void showOriginalTranslationDialogIfAvailable(Context context, RecipeEntity recipe) {
        if (context == null || recipe == null || !RecipeDetailHelper.hasText(recipe.getSourceLanguage())) {
            return;
        }
        StringBuilder body = new StringBuilder();
        if (RecipeDetailHelper.hasText(recipe.getOriginalName())) {
            body.append(recipe.getOriginalName()).append("\n\n");
        }
        if (RecipeDetailHelper.hasText(recipe.getOriginalIngredients())) {
            body.append(recipe.getOriginalIngredients()).append("\n\n");
        }
        if (RecipeDetailHelper.hasText(recipe.getOriginalInstructions())) {
            body.append(recipe.getOriginalInstructions());
        }
        if (body.length() == 0) return;
        new MaterialAlertDialogBuilder(context)
                .setTitle(context.getString(R.string.dialog_original_text_title, recipe.getSourceLanguage()))
                .setMessage(body.toString().trim())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    public static void showPantryDeductionDialog(
            Context context,
            List<PantryItemEntity> matchedItems,
            PantryDeductCallback callback) {
        if (context == null || matchedItems == null || matchedItems.isEmpty()) return;
        String[] labels = new String[matchedItems.size()];
        boolean[] checked = new boolean[matchedItems.size()];
        for (int i = 0; i < matchedItems.size(); i++) {
            PantryItemEntity p = matchedItems.get(i);
            labels[i] = p.getName();
            checked[i] = true;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.cook_log_deduct_pantry_title)
                .setMultiChoiceItems(labels, checked, (d, idx, isChecked) -> checked[idx] = isChecked)
                .setPositiveButton(R.string.cook_log_deduct_pantry_apply, (d, w) -> {
                    List<PantryItemEntity> selected = new ArrayList<>();
                    for (int i = 0; i < matchedItems.size(); i++) {
                        if (checked[i]) selected.add(matchedItems.get(i));
                    }
                    callback.onMarkItemsUsed(selected);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
