// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure utility for extracting pantry-ready item names and quantities from
 * pasted grocery bills, receipts, or order summaries (Blinkit, Zepto,
 * Instamart, BigBasket, DMart, or plain WhatsApp shopping bills).
 *
 * <p>Filters out totals, taxes (GST/CGST/SGST), fees, order metadata, dates,
 * phone numbers, addresses, and trailing prices without calling any network.
 */
public final class BillTextParserUtil {

    public static final class ParsedBillItem {
        public final String name;
        public final String quantity;

        public ParsedBillItem(String name, String quantity) {
            this.name = name != null ? name.trim() : "";
            this.quantity = quantity != null && !quantity.trim().isEmpty()
                    ? quantity.trim()
                    : GroceryGroupingHelper.PANTRY_IN_STOCK;
        }
    }

    private static final Pattern QUANTITY_TAIL_PATTERN = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?\\s*(?:kg|kgs|g|gm|gms|grams?|ml|l|litre|liter|pcs?|pack|packs|packet|packets|dozen|dz|bunch|bottle|bottles|box|jar|can))\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern MULTIPLIER_PREFIX_PATTERN = Pattern.compile(
            "^\\s{0,10}(\\d{1,9})\\s{0,10}[xX×]\\s{1,10}(.+)$");
    private static final Pattern TRAILING_PRICE_PATTERN = Pattern.compile(
            "(?:\\s{0,10}[-–|:]?\\s{0,10}(?:₹|rs\\.?|inr|\\$)?\\s{0,10}\\d{1,9}(?:\\.\\d{1,2})?\\s{0,10}){1,3}$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_INDEX_PATTERN = Pattern.compile("^\\s{0,10}\\d{1,9}[.)]\\s{1,10}");

    private static final String[] NOISE_CONTAINS = {
            "subtotal", "sub total", "grand total", "net total", "bill total", "total amount",
            "amount paid", "to pay", "balance due", "cgst", "sgst", "igst", "gst", "vat",
            "tax", "delivery fee", "delivery charge", "handling fee", "handling charge",
            "packaging charge", "platform fee", "small cart fee", "convenience fee",
            "discount", "savings", "saved", "coupon", "promo", "cashback", "wallet",
            "round off", "rounding", "invoice", "order id", "order #", "bill no",
            "receipt no", "transaction id", "txn id", "gstin", "fssai", "thank you",
            "visit again", "customer care", "helpline", "paid via", "payment mode",
            "upi", "credit card", "debit card", "cash on delivery", "blinkit", "zepto",
            "instamart", "bigbasket", "swiggy", "zomato", "dmart", "reliance smart",
            "www.", "http://", "https://", "date:", "time:"
    };

    private BillTextParserUtil() {
    }

    /** Extracts deduplicated grocery items and quantities from raw bill text. */
    public static List<ParsedBillItem> parseBillText(String rawBillText) {
        if (rawBillText == null || rawBillText.trim().isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, ParsedBillItem> items = new LinkedHashMap<>();
        String[] lines = rawBillText.replace("\r\n", "\n").replace('\r', '\n').split("\n");

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.length() < 2 || line.length() > 140) continue;
            if (isNoiseLine(line)) continue;

            // Strip list index ("1. ") or bullet markers.
            line = line.replaceFirst("^[•\\-*]{1,5}\\s{0,10}", "");
            line = LEADING_INDEX_PATTERN.matcher(line).replaceFirst("").trim();

            String qtyPrefix = "";
            Matcher mult = MULTIPLIER_PREFIX_PATTERN.matcher(line);
            if (mult.matches()) {
                qtyPrefix = mult.group(1) + "x";
                line = mult.group(2).trim();
            }

            // Remove trailing prices ("₹140.00", "Rs 66", "- 90.00", "140").
            String withoutPrice = TRAILING_PRICE_PATTERN.matcher(line).replaceFirst("").trim();
            // Remove standalone currency tokens if any remain.
            withoutPrice = withoutPrice.replaceAll("(?i)\\b(?:rs\\.?|inr)\\b", "")
                    .replace("₹", "")
                    .replaceAll("\\s+", " ")
                    .trim();

            // Extract embedded weight/pack quantity (e.g. "500ml", "1 kg", "200g").
            String unitQty = "";
            Matcher qm = QUANTITY_TAIL_PATTERN.matcher(withoutPrice);
            if (qm.find()) {
                unitQty = qm.group(1).trim();
                withoutPrice = (withoutPrice.substring(0, qm.start()) + " "
                        + withoutPrice.substring(qm.end()))
                        .replaceAll("\\s+", " ")
                        .replaceAll("^[\\s,\\-–:]{1,20}|[\\s,\\-–:]{1,20}$", "")
                        .trim();
            }

            // Clean remaining edge punctuation.
            String cleanName = withoutPrice.replaceAll("^[\\s,\\-–:|/()]{1,20}|[\\s,\\-–:|/()]{1,20}$", "").trim();
            if (cleanName.length() < 2 || !containsLetter(cleanName)) continue;
            if (isNoiseLine(cleanName)) continue;

            String combinedQty = combineQuantity(qtyPrefix, unitQty);
            String dedupKey = cleanName.toLowerCase(Locale.ROOT);
            if (!items.containsKey(dedupKey)) {
                items.put(dedupKey, new ParsedBillItem(cleanName, combinedQty));
            }
        }
        return new ArrayList<>(items.values());
    }

    private static String combineQuantity(String prefix, String unitQty) {
        if (!prefix.isEmpty() && !unitQty.isEmpty()) return prefix + " " + unitQty;
        if (!unitQty.isEmpty()) return unitQty;
        if (!prefix.isEmpty()) return prefix;
        return GroceryGroupingHelper.PANTRY_IN_STOCK;
    }

    private static boolean isNoiseLine(String line) {
        String lower = line.toLowerCase(Locale.ROOT).trim();
        if ("total".equals(lower) || lower.startsWith("total ") || lower.startsWith("total:")
                || "qty".equals(lower) || "item".equals(lower) || "items".equals(lower)
                || "price".equals(lower) || "amount".equals(lower) || "mrp".equals(lower)) {
            return true;
        }
        // Date/timestamp lines or separator lines.
        if (lower.matches("^[\\-=*_.\\s]{3,}$")) return true;
        if (lower.matches("^\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{2,4}.*")) return true;
        if (lower.matches("^\\+?\\d[\\d\\s\\-]{8,14}$")) return true;
        for (String noise : NOISE_CONTAINS) {
            if (lower.contains(noise)) return true;
        }
        return false;
    }

    private static boolean containsLetter(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isLetter(text.charAt(i))) return true;
        }
        return false;
    }
}
