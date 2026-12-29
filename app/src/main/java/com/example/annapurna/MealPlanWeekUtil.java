// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class MealPlanWeekUtil {

    private MealPlanWeekUtil() {
    }

    public static String getCurrentWeekStartDate() {
        return getWeekStartDate(System.currentTimeMillis());
    }

    public static String getPreviousWeekStartDate() {
        Calendar calendar = Calendar.getInstance(Locale.US);
        calendar.setTimeInMillis(System.currentTimeMillis());
        calendar.add(Calendar.DAY_OF_YEAR, -7);
        return getWeekStartDate(calendar.getTimeInMillis());
    }

    static String getWeekStartDate(long timestamp) {
        Calendar calendar = Calendar.getInstance(Locale.US);
        calendar.setTimeInMillis(timestamp);
        int daysSinceMonday = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        calendar.add(Calendar.DAY_OF_YEAR, -daysSinceMonday);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(calendar.getTimeInMillis()));
    }
}
