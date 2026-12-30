// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;

import static org.junit.Assert.assertEquals;

public class MealPlanWeekUtilTest {

    @Test
    public void weekStartUsesMondayForMondayAndSunday() {
        Calendar calendar = Calendar.getInstance(Locale.US);
        calendar.set(2026, Calendar.DECEMBER, 28, 12, 0, 0);
        assertEquals("2026-12-28", MealPlanWeekUtil.getWeekStartDate(calendar.getTimeInMillis()));

        calendar.set(2027, Calendar.JANUARY, 3, 12, 0, 0);
        assertEquals("2026-12-28", MealPlanWeekUtil.getWeekStartDate(calendar.getTimeInMillis()));
    }

    @Test
    public void normalizeWeekStartDateUsesMondayAndFallsBackForInvalidValues() {
        assertEquals("2026-12-28", MealPlanWeekUtil.normalizeWeekStartDate("2027-01-03"));
        assertEquals(MealPlanWeekUtil.getCurrentWeekStartDate(),
                MealPlanWeekUtil.normalizeWeekStartDate("not a date"));
        assertEquals(MealPlanWeekUtil.getCurrentWeekStartDate(),
                MealPlanWeekUtil.normalizeWeekStartDate("2026-02-30"));
        assertEquals(MealPlanWeekUtil.getCurrentWeekStartDate(),
                MealPlanWeekUtil.normalizeWeekStartDate(null));
    }
}
