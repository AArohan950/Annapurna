// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Interactive localized dialog menu wiring the offline kitchen companion
 * engines into {@link RecipeDetailActivity} without extra layout bloat.
 */
public final class KitchenToolsDialogHelper {

    private KitchenToolsDialogHelper() {
    }

    public static void showMenu(Activity activity, RecipeEntity recipe, int currentServings) {
        if (activity == null || recipe == null) return;
        CharSequence[] options = new CharSequence[] {
                activity.getString(R.string.kitchen_tools_opt_substitutes),
                activity.getString(R.string.kitchen_tools_opt_whistle),
                activity.getString(R.string.kitchen_tools_opt_tadka),
                activity.getString(R.string.kitchen_tools_opt_converter),
                activity.getString(R.string.kitchen_tools_opt_leftovers),
                activity.getString(R.string.kitchen_tools_opt_vrat_mild),
                activity.getString(R.string.kitchen_tools_opt_story),
                activity.getString(R.string.kitchen_tools_opt_versions),
                activity.getString(R.string.kitchen_tools_opt_qr_copy),
                activity.getString(R.string.kitchen_tools_opt_print_pdf),
                activity.getString(R.string.kitchen_tools_opt_seasons)
        };
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.kitchen_tools_title)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showSubstitutesDialog(activity, recipe);
                            break;
                        case 1:
                            showWhistleTargetPicker(activity);
                            break;
                        case 2:
                            showTadkaOrderDialog(activity);
                            break;
                        case 3:
                            showUnitConverterDialog(activity);
                            break;
                        case 4:
                            showLeftoverPicker(activity);
                            break;
                        case 5:
                            showVratAndMildDialog(activity, recipe);
                            break;
                        case 6:
                            showFamilyStoryDialog(activity, recipe);
                            break;
                        case 7:
                            showVersionHistoryDialog(activity, recipe);
                            break;
                        case 8:
                            copyCompactQrPayload(activity, recipe);
                            break;
                        case 9:
                            showPrintOptionsDialog(activity, recipe, currentServings);
                            break;
                        case 10:
                            showSeasonsAndMilestonesDialog(activity);
                            break;
                        default:
                            break;
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showSubstitutesDialog(Context context, RecipeEntity recipe) {
        List<String> lines = RecipeScalerUtil.parseIngredientLines(recipe.getIngredients());
        StringBuilder body = new StringBuilder();
        for (String line : lines) {
            List<String> subs = IndianKitchenCompanionUtil.findSubstitutes(line);
            if (!subs.isEmpty()) {
                body.append(line.trim()).append("\n");
                for (String s : subs) {
                    body.append("  * ").append(s).append("\n");
                }
                body.append("\n");
            }
        }
        String message = body.length() == 0
                ? context.getString(R.string.kitchen_tools_substitutes_none)
                : body.toString().trim();
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_opt_substitutes)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static void showWhistleTargetPicker(Context context) {
        final int[] targets = new int[] { 2, 3, 4, 5, 6 };
        CharSequence[] labels = new CharSequence[targets.length];
        for (int i = 0; i < targets.length; i++) {
            labels[i] = String.valueOf(targets[i]);
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_whistle_target_title)
                .setItems(labels, (d, which) ->
                        showWhistleCounterDialog(context, new IndianKitchenCompanionUtil.WhistleCounter(targets[which])))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showWhistleCounterDialog(
            Context context, IndianKitchenCompanionUtil.WhistleCounter counter) {
        int res = counter.isDone()
                ? R.string.kitchen_tools_whistle_done_format
                : R.string.kitchen_tools_whistle_progress_format;
        String message = context.getString(res, counter.getCurrent(), counter.getTarget());
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_opt_whistle)
                .setMessage(message)
                .setPositiveButton(R.string.kitchen_tools_whistle_plus_one, (d, w) -> {
                    counter.increment();
                    showWhistleCounterDialog(context, counter);
                })
                .setNeutralButton(R.string.kitchen_tools_whistle_reset, (d, w) -> {
                    counter.reset();
                    showWhistleCounterDialog(context, counter);
                })
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }

    private static void showTadkaOrderDialog(Context context) {
        String body = TextUtils.join("\n\n", IndianKitchenCompanionUtil.TADKA_ORDER_STEPS);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_opt_tadka)
                .setMessage(body)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static void showUnitConverterDialog(Context context) {
        String body = String.format(Locale.ROOT,
                "1 katori = %.0f ml\n"
                        + "1 cup atta = %.0f g\n"
                        + "1 cup rice = %.0f g\n"
                        + "1 tbsp = %.0f ml\n"
                        + "1 tsp = %.0f ml\n"
                        + "1 oz = %.1f g\n"
                        + "1 lb = %.2f kg\n"
                        + "180 C = %.0f F\n"
                        + "350 F = %.0f C",
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "katori", "ml"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "cup_atta", "g"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "cup_rice", "g"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "tbsp", "ml"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "tsp", "ml"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "oz", "g"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(1, "lb", "kg"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(180, "c", "f"),
                BudgetPlanningAndHouseholdUtil.convertKitchenUnit(350, "f", "c"));
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_converter_title)
                .setMessage(body)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static void showLeftoverPicker(Context context) {
        final String[] keys = new String[] { "rice", "dal", "roti", "idli", "paneer", "bread" };
        CharSequence[] labels = new CharSequence[] {
                context.getString(R.string.kitchen_tools_leftover_rice),
                context.getString(R.string.kitchen_tools_leftover_dal),
                context.getString(R.string.kitchen_tools_leftover_roti),
                context.getString(R.string.kitchen_tools_leftover_idli),
                context.getString(R.string.kitchen_tools_leftover_paneer),
                context.getString(R.string.kitchen_tools_leftover_bread)
        };
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_leftovers_title)
                .setItems(labels, (d, which) -> {
                    List<String> ideas = IndianKitchenCompanionUtil.findLeftoverRemixes(keys[which]);
                    new MaterialAlertDialogBuilder(context)
                            .setTitle(labels[which])
                            .setMessage(TextUtils.join("\n* ", prefixFirst(ideas)))
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static List<String> prefixFirst(List<String> items) {
        List<String> out = new ArrayList<>();
        if (items == null || items.isEmpty()) return out;
        out.add("* " + items.get(0));
        for (int i = 1; i < items.size(); i++) {
            out.add(items.get(i));
        }
        return out;
    }

    private static void showVratAndMildDialog(Context context, RecipeEntity recipe) {
        StringBuilder sb = new StringBuilder();
        sb.append(context.getString(R.string.kitchen_tools_vrat_header)).append("\n");
        List<String> swaps = IndianKitchenCompanionUtil.findVratSubstitutions(recipe.getIngredients());
        if (swaps.isEmpty()) {
            sb.append(context.getString(R.string.kitchen_tools_vrat_none)).append("\n");
        } else {
            for (String s : swaps) {
                sb.append("* ").append(s).append("\n");
            }
        }
        sb.append("\n").append(context.getString(R.string.kitchen_tools_mild_header)).append("\n");
        sb.append(IndianKitchenCompanionUtil.buildMildVariantNote(recipe.getIngredients()));
        int soakHours = IndianKitchenCompanionUtil.detectSoakOrFermentHours(
                (recipe.getName() == null ? "" : recipe.getName()) + " "
                        + (recipe.getIngredients() == null ? "" : recipe.getIngredients()) + " "
                        + (recipe.getInstructions() == null ? "" : recipe.getInstructions()));
        if (soakHours > 0) {
            sb.append("\n\n").append(context.getString(R.string.kitchen_tools_soak_header_format, soakHours));
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_opt_vrat_mild)
                .setMessage(sb.toString().trim())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static void showFamilyStoryDialog(Context context, RecipeEntity recipe) {
        EditText input = new EditText(context);
        input.setHint(R.string.kitchen_tools_story_hint);
        input.setText(SharingCookbookAndVersioningUtil.getFamilyStory(context, recipe.getId()));
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_opt_story)
                .setView(input)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    SharingCookbookAndVersioningUtil.saveFamilyStory(
                            context, recipe.getId(), input.getText().toString());
                    Toast.makeText(context, R.string.kitchen_tools_story_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showVersionHistoryDialog(Context context, RecipeEntity recipe) {
        List<SharingCookbookAndVersioningUtil.VersionSnapshot> list =
                SharingCookbookAndVersioningUtil.listVersionSnapshots(context, recipe.getId());
        String body;
        if (list.isEmpty()) {
            body = context.getString(R.string.kitchen_tools_versions_empty);
        } else {
            DateFormat fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            StringBuilder sb = new StringBuilder();
            for (SharingCookbookAndVersioningUtil.VersionSnapshot v : list) {
                sb.append("* ").append(fmt.format(new Date(v.savedAtMillis)))
                        .append("  ").append(v.name).append("\n");
            }
            body = sb.toString().trim();
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.kitchen_tools_opt_versions)
                .setMessage(body)
                .setPositiveButton(R.string.kitchen_tools_versions_save, (d, w) -> {
                    SharingCookbookAndVersioningUtil.VersionSnapshot snap =
                            new SharingCookbookAndVersioningUtil.VersionSnapshot(
                                    System.currentTimeMillis(),
                                    recipe.getName(),
                                    recipe.getIngredients(),
                                    recipe.getInstructions(),
                                    recipe.getCookingNotes());
                    SharingCookbookAndVersioningUtil.saveVersionSnapshot(context, recipe.getId(), snap);
                    Toast.makeText(context, R.string.kitchen_tools_versions_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }

    private static void copyCompactQrPayload(Context context, RecipeEntity recipe) {
        String payload = SharingCookbookAndVersioningUtil.encodeCompactQrPayload(recipe);
        if (payload.isEmpty()) {
            Toast.makeText(context, R.string.kitchen_tools_qr_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(recipe.getName(), payload));
        }
        Toast.makeText(context, R.string.kitchen_tools_qr_copied, Toast.LENGTH_SHORT).show();
    }

    private static void showPrintOptionsDialog(
            Activity activity, RecipeEntity recipe, int currentServings) {
        CharSequence[] choices = new CharSequence[] {
                activity.getString(R.string.kitchen_tools_print_single),
                activity.getString(R.string.kitchen_tools_print_cookbook)
        };
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.kitchen_tools_opt_print_pdf)
                .setItems(choices, (d, which) -> {
                    if (which == 0) {
                        RecipePrintHelper.printRecipe(activity, recipe, currentServings);
                    } else {
                        printMiniCookbook(activity, recipe);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void printMiniCookbook(Activity activity, RecipeEntity fallbackRecipe) {
        String title = activity.getString(R.string.app_name);
        String dedication = activity.getString(R.string.kitchen_tools_cookbook_dedication);
        String job = activity.getString(R.string.kitchen_tools_cookbook_job);
        if (activity.getApplication() instanceof AnnapurnaApp) {
            ((AnnapurnaApp) activity.getApplication()).getDiskIOExecutor().execute(() -> {
                List<RecipeEntity> all = AppDatabase.getInstance(activity.getApplicationContext())
                        .recipeDao().getAllRecipesList();
                if (all == null || all.isEmpty()) {
                    all = new ArrayList<>();
                    all.add(fallbackRecipe);
                }
                String html = SharingCookbookAndVersioningUtil.buildCookbookHtml(title, dedication, all);
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        RecipePrintHelper.printHtml(activity, html, job);
                    }
                });
            });
        } else {
            List<RecipeEntity> single = new ArrayList<>();
            single.add(fallbackRecipe);
            String html = SharingCookbookAndVersioningUtil.buildCookbookHtml(title, dedication, single);
            RecipePrintHelper.printHtml(activity, html, job);
        }
    }

    private static void showSeasonsAndMilestonesDialog(Activity activity) {
        int month = Calendar.getInstance().get(Calendar.MONTH) + 1;
        List<String> produce = DiscoveryDelightAndSeasonsUtil.getSeasonalProduce(month);
        if (activity.getApplication() instanceof AnnapurnaApp) {
            ((AnnapurnaApp) activity.getApplication()).getDiskIOExecutor().execute(() -> {
                List<RecipeEntity> all = AppDatabase.getInstance(activity.getApplicationContext())
                        .recipeDao().getAllRecipesList();
                int totalCooked = 0;
                if (all != null) {
                    for (RecipeEntity r : all) {
                        totalCooked += Math.max(0, r.getCookCount());
                    }
                }
                Set<String> cuisines = DiscoveryDelightAndSeasonsUtil.discoverCuisines(all);
                List<String> badges = DiscoveryDelightAndSeasonsUtil.computeMilestones(
                        all == null ? 0 : all.size(), totalCooked, cuisines.size());
                String message = formatSeasonsMessage(activity, produce, cuisines.size(), badges);
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        new MaterialAlertDialogBuilder(activity)
                                .setTitle(R.string.kitchen_tools_opt_seasons)
                                .setMessage(message)
                                .setPositiveButton(android.R.string.ok, null)
                                .show();
                    }
                });
            });
        } else {
            String message = formatSeasonsMessage(activity, produce, 0, new ArrayList<>());
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.kitchen_tools_opt_seasons)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        }
    }

    private static String formatSeasonsMessage(
            Context context, List<String> produce, int cuisinesCount, List<String> badges) {
        StringBuilder sb = new StringBuilder();
        sb.append(context.getString(R.string.kitchen_tools_seasons_header)).append("\n");
        for (String item : produce) {
            sb.append("* ").append(item).append("\n");
        }
        sb.append("\n").append(context.getString(R.string.kitchen_tools_cuisines_header_format, cuisinesCount));
        sb.append("\n\n").append(context.getString(R.string.kitchen_tools_milestones_header)).append("\n");
        if (badges.isEmpty()) {
            sb.append(context.getString(R.string.kitchen_tools_milestones_none));
        } else {
            for (String b : badges) {
                sb.append("* ").append(b).append("\n");
            }
        }
        return sb.toString().trim();
    }
}
