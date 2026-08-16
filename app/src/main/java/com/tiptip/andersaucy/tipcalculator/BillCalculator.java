package com.tiptip.andersaucy.tipcalculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Pure bill math kept separate from Android UI code so it can be tested. */
public final class BillCalculator {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private BillCalculator() { }

    public static BigDecimal billTotal(BigDecimal subtotal,
                                       BigDecimal tax,
                                       BigDecimal tipPercent) {
        requireNonNegative(subtotal, "Subtotal");
        requireNonNegative(tax, "Tax");
        requireNonNegative(tipPercent, "Tip percentage");

        BigDecimal tip = subtotal.multiply(tipPercent)
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
        return subtotal.add(tax).add(tip).setScale(2, RoundingMode.HALF_UP);
    }

    private static void requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(label + " cannot be negative");
        }
    }
}
