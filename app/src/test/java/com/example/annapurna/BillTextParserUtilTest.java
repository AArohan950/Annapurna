// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BillTextParserUtilTest {

    @Test
    public void parsesIndianGroceryBillAndFiltersNoiseLines() {
        String bill = "Blinkit Order #12345\n"
                + "28/12/2026 18:30\n"
                + "2 x Amul Milk 500ml ₹66.00\n"
                + "1. Basmati Rice 1kg - 140.00\n"
                + "Paneer 200g Rs 90\n"
                + "Onions 1 kg 40\n"
                + "Subtotal: 336.00\n"
                + "CGST 2.5%: 8.40\n"
                + "Delivery Fee: 25.00\n"
                + "Grand Total: 369.40\n"
                + "Thank you! Visit again";

        List<BillTextParserUtil.ParsedBillItem> items = BillTextParserUtil.parseBillText(bill);
        assertEquals(4, items.size());
        assertEquals("Amul Milk", items.get(0).name);
        assertEquals("2x 500ml", items.get(0).quantity);
        assertEquals("Basmati Rice", items.get(1).name);
        assertEquals("1kg", items.get(1).quantity);
        assertEquals("Paneer", items.get(2).name);
        assertEquals("200g", items.get(2).quantity);
        assertEquals("Onions", items.get(3).name);
        assertEquals("1 kg", items.get(3).quantity);
    }

    @Test
    public void deduplicatesAndHandlesBlankInput() {
        assertTrue(BillTextParserUtil.parseBillText("").isEmpty());
        assertTrue(BillTextParserUtil.parseBillText(null).isEmpty());
        List<BillTextParserUtil.ParsedBillItem> items =
                BillTextParserUtil.parseBillText("Spinach 250g ₹30\nSpinach 250g ₹30\n");
        assertEquals(1, items.size());
    }
}
