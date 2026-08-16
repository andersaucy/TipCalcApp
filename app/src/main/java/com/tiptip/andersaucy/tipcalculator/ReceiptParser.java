package com.tiptip.andersaucy.tipcalculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReceiptParser {
    private static final Pattern MONEY = Pattern.compile("\\$?([0-9,]+[. ]\\d{2})");
    private static final Pattern ITEM = Pattern.compile(
            "^[^A-Za-z0-9]*(?:(\\d+)\\s+)?(.+?)\\s+\\$?([0-9,]+[. ]\\d{2}).*$");

    public static final class Item {
        public final String name;
        public final BigDecimal price;
        Item(String name, BigDecimal price) { this.name = name; this.price = price; }
    }

    public static final class Result {
        public final List<Item> items = new ArrayList<>();
        public BigDecimal subtotal = BigDecimal.ZERO;
        public BigDecimal tax = BigDecimal.ZERO;
    }

    private ReceiptParser() { }

    public static Result parse(String rawText) {
        Result result = new Result();
        String pendingName = null;
        String pendingTotal = null;
        int pendingQuantity = 1;
        for (String raw : rawText.split("\\r?\\n")) {
            String line = raw.trim().replaceAll("\\s+", " ");
            if (line.isEmpty()) continue;
            String lower = line.toLowerCase(Locale.US).replaceFirst("^[^a-z0-9]+", "");
            Matcher money = MONEY.matcher(line);
            boolean hasMoney = money.find();
            boolean subtotalLabel = lower.matches("^sub\\s*total\\b.*");
            boolean taxLabel = lower.matches("^(?:sales\\s+)?tax\\b.*");
            if (subtotalLabel && hasMoney) {
                result.subtotal = amount(money.group(1));
                pendingName = null;
                pendingTotal = null;
                pendingQuantity = 1;
                continue;
            }
            if (taxLabel && hasMoney) {
                result.tax = amount(money.group(1));
                pendingName = null;
                pendingTotal = null;
                pendingQuantity = 1;
                continue;
            }
            if ((subtotalLabel || taxLabel) && !hasMoney) {
                pendingTotal = subtotalLabel ? "subtotal" : "tax";
                pendingName = null;
                pendingQuantity = 1;
                continue;
            }
            if (hasMoney && pendingTotal != null) {
                if (pendingTotal.equals("subtotal")) result.subtotal = amount(money.group(1));
                else result.tax = amount(money.group(1));
                pendingTotal = null;
                continue;
            }
            if (lower.matches("^(tip|gratuity|total|balance).*")) {
                pendingName = null;
                pendingTotal = null;
                pendingQuantity = 1;
                continue;
            }
            if (isMetadata(lower, line)) {
                pendingName = null;
                pendingTotal = null;
                pendingQuantity = 1;
                continue;
            }
            Matcher item = ITEM.matcher(line);
            if (item.matches() && item.group(2).replaceAll("[^A-Za-z]", "").length() >= 3) {
                int quantity = item.group(1) == null ? 1 : Math.max(1, Integer.parseInt(item.group(1)));
                BigDecimal unit = amount(item.group(3)).divide(
                        BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP);
                for (int i = 0; i < quantity; i++) result.items.add(new Item(item.group(2), unit));
                pendingName = null;
                pendingQuantity = 1;
            } else if (hasMoney && pendingName != null) {
                BigDecimal unit = amount(money.group(1)).divide(
                        BigDecimal.valueOf(pendingQuantity), 2, RoundingMode.HALF_UP);
                for (int i = 0; i < pendingQuantity; i++) result.items.add(new Item(pendingName, unit));
                pendingName = null;
                pendingQuantity = 1;
            } else if (!hasMoney) {
                Matcher quantity = Pattern.compile("^(\\d+)\\s+(.+)$").matcher(line);
                pendingQuantity = quantity.matches() ? Integer.parseInt(quantity.group(1)) : 1;
                pendingName = line.replaceFirst("^\\d+\\s+", "");
            }
        }
        if (result.subtotal.signum() == 0) {
            for (Item item : result.items) result.subtotal = result.subtotal.add(item.price);
        }
        return result;
    }

    private static BigDecimal amount(String value) {
        return new BigDecimal(value.replace(",", "").replace(' ', '.'));
    }

    private static boolean isMetadata(String lower, String line) {
        return lower.matches(".*\\b(server|check|guest|ordered|visa|credit|time|sale|input|transaction|approved|auth)\\b.*")
                || line.contains("/") || line.contains(":")
                || lower.matches(".*\\b(st|street|ave|avenue|road|rd|suite|ste|ny|new york)\\b.*\\d.*");
    }
}
